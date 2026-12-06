package com.sajid.neuraluniverse.ui

import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

internal class BrainAssetException(message: String, cause: Throwable? = null) : Exception(message, cause)

internal object BrainGlbLoader {
    private const val MAX_ASSET_BYTES = 20 * 1024 * 1024
    private const val GLB_MAGIC = 0x46546C67
    private const val JSON_CHUNK = 0x4E4F534A
    private const val BIN_CHUNK = 0x004E4942

    fun load(input: InputStream): List<BrainMesh> {
        val bytes = try {
            input.use { stream ->
                val output = ByteArrayOutputStream()
                val chunk = ByteArray(8192)
                while (true) {
                    val read = stream.read(chunk)
                    if (read < 0) break
                    if (output.size() + read > MAX_ASSET_BYTES) {
                        throw BrainAssetException("The brain model asset exceeds the supported size.")
                    }
                    output.write(chunk, 0, read)
                }
                output.toByteArray()
            }
        } catch (error: IOException) {
            throw BrainAssetException("Unable to read the brain model asset.", error)
        }
        if (bytes.size < 20) throw BrainAssetException("The brain model asset is incomplete.")

        val container = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (container.int != GLB_MAGIC) throw BrainAssetException("The brain model is not a binary glTF file.")
        if (container.int != 2) throw BrainAssetException("Only binary glTF 2.0 models are supported.")
        if (container.int != bytes.size) throw BrainAssetException("The brain model length is invalid.")

        val jsonLength = readChunkLength(container, bytes.size)
        if (container.int != JSON_CHUNK || jsonLength % 4 != 0 || jsonLength > container.remaining()) {
            throw BrainAssetException("The brain model JSON chunk is invalid.")
        }
        val jsonBytes = ByteArray(jsonLength)
        container.get(jsonBytes)

        if (container.remaining() < 8) throw BrainAssetException("The brain model has no binary geometry chunk.")
        val binaryLength = readChunkLength(container, bytes.size)
        if (container.int != BIN_CHUNK || binaryLength % 4 != 0 || binaryLength != container.remaining()) {
            throw BrainAssetException("The brain model binary chunk is invalid.")
        }
        val binaryStart = container.position()
        val binary = ByteBuffer.wrap(bytes, binaryStart, binaryLength).slice().order(ByteOrder.LITTLE_ENDIAN)

        return try {
            parse(JSONObject(String(jsonBytes, Charsets.UTF_8).trim()), binary)
        } catch (error: JSONException) {
            throw BrainAssetException("The brain model contains invalid glTF metadata.", error)
        } catch (error: IndexOutOfBoundsException) {
            throw BrainAssetException("The brain model contains an out-of-range data reference.", error)
        }
    }

    private fun readChunkLength(buffer: ByteBuffer, totalLength: Int): Int {
        if (buffer.remaining() < 8) throw BrainAssetException("The brain model has a truncated chunk header.")
        val length = buffer.int
        if (length < 0 || length > totalLength) throw BrainAssetException("The brain model has an invalid chunk length.")
        return length
    }

    private fun parse(root: JSONObject, binary: ByteBuffer): List<BrainMesh> {
        if (root.getJSONObject("asset").getString("version") != "2.0") {
            throw BrainAssetException("Only glTF 2.0 brain models are supported.")
        }
        if ((root.optJSONArray("extensionsRequired")?.length() ?: 0) > 0 ||
            (root.optJSONArray("extensionsUsed")?.length() ?: 0) > 0
        ) {
            throw BrainAssetException("The brain model uses an unsupported glTF extension.")
        }

        val buffers = root.getJSONArray("buffers")
        if (buffers.length() != 1 || buffers.getJSONObject(0).has("uri") ||
            buffers.getJSONObject(0).getInt("byteLength") > binary.capacity()
        ) {
            throw BrainAssetException("The brain model buffer declaration is invalid.")
        }
        val bufferViews = root.getJSONArray("bufferViews")
        val accessors = root.getJSONArray("accessors")
        val nodes = root.getJSONArray("nodes")
        val meshes = root.getJSONArray("meshes")
        val sceneIndex = root.optInt("scene", 0)
        val scene = root.getJSONArray("scenes").getJSONObject(sceneIndex)
        val rootNodes = scene.getJSONArray("nodes")
        val result = ArrayList<BrainMesh>()
        val foundRegions = HashSet<String>()
        val activeNodes = HashSet<Int>()

        fun visitNode(nodeIndex: Int, parentTransform: FloatArray, depth: Int) {
            if (depth > 64 || !activeNodes.add(nodeIndex)) {
                throw BrainAssetException("The brain model contains an invalid node hierarchy.")
            }
            try {
                if (nodeIndex !in 0 until nodes.length()) {
                    throw BrainAssetException("The brain model references an invalid node.")
                }
                val node = nodes.getJSONObject(nodeIndex)
                val transform = multiplyMatrices(parentTransform, nodeTransform(node))
                if (node.has("mesh")) {
                    val id = node.optString("name")
                    val region = brainRegions.firstOrNull { it.id == id }
                        ?: throw BrainAssetException("The brain model contains an unknown region.")
                    val meshIndex = node.getInt("mesh")
                    if (meshIndex !in 0 until meshes.length()) {
                        throw BrainAssetException("The brain model references an invalid mesh.")
                    }
                    val primitives = meshes.getJSONObject(meshIndex).getJSONArray("primitives")
                    if (primitives.length() == 0) {
                        throw BrainAssetException("The brain model contains an empty region.")
                    }
                    foundRegions.add(id)
                    for (primitiveIndex in 0 until primitives.length()) {
                        val primitive = primitives.getJSONObject(primitiveIndex)
                        if (primitive.optInt("mode", 4) != 4) {
                            throw BrainAssetException("Only triangle primitives are supported in the brain model.")
                        }
                        val attributes = primitive.getJSONObject("attributes")
                        val positions = readFloatAccessor(
                            attributes.getInt("POSITION"), 3, accessors, bufferViews, binary
                        )
                        val normals = readFloatAccessor(
                            attributes.getInt("NORMAL"), 3, accessors, bufferViews, binary
                        )
                        val indices = readIndexAccessor(
                            primitive.getInt("indices"), accessors, bufferViews, binary
                        )
                        if (positions.isEmpty() || positions.size != normals.size || indices.isEmpty() ||
                            indices.size % 3 != 0
                        ) {
                            throw BrainAssetException("The brain model contains an incomplete triangle mesh.")
                        }
                        if (indices.any { (it.toInt() and 0xffff) >= positions.size / 3 }) {
                            throw BrainAssetException("The brain model contains an invalid vertex index.")
                        }
                        transformGeometry(positions, normals, transform)
                        result.add(BrainMesh(id, region.layer, positions, normals, indices))
                    }
                }
                val children = node.optJSONArray("children") ?: return
                for (child in 0 until children.length()) visitNode(children.getInt(child), transform, depth + 1)
            } finally {
                activeNodes.remove(nodeIndex)
            }
        }

        val identity = identityMatrix()
        for (index in 0 until rootNodes.length()) visitNode(rootNodes.getInt(index), identity, 0)
        val expected = brainRegions.map { it.id }.toSet()
        if (foundRegions != expected || result.isEmpty()) {
            throw BrainAssetException("The brain model is missing one or more selectable regions.")
        }
        return result
    }

    private fun readFloatAccessor(
        accessorIndex: Int,
        components: Int,
        accessors: org.json.JSONArray,
        bufferViews: org.json.JSONArray,
        binary: ByteBuffer
    ): FloatArray {
        val accessor = getAccessor(accessorIndex, "VEC$components", 5126, accessors)
        val (view, offset, stride) = getView(accessor, bufferViews, binary.capacity(), components * 4)
        val count = accessor.getInt("count")
        val values = FloatArray(count * components)
        for (vertex in 0 until count) {
            for (component in 0 until components) {
                values[vertex * components + component] =
                    binary.getFloat(offset + vertex * stride + component * 4)
            }
        }
        if (view.getInt("buffer") != 0) throw BrainAssetException("The brain model references an unsupported buffer.")
        return values
    }

    private fun readIndexAccessor(
        accessorIndex: Int,
        accessors: org.json.JSONArray,
        bufferViews: org.json.JSONArray,
        binary: ByteBuffer
    ): ShortArray {
        val accessor = getAccessor(accessorIndex, "SCALAR", 5123, accessors)
        val (view, offset, stride) = getView(accessor, bufferViews, binary.capacity(), 2)
        if (stride != 2) throw BrainAssetException("The brain model uses an unsupported index stride.")
        if (view.getInt("buffer") != 0) throw BrainAssetException("The brain model references an unsupported buffer.")
        val values = ShortArray(accessor.getInt("count"))
        for (index in values.indices) values[index] = binary.getShort(offset + index * stride)
        return values
    }

    private fun getAccessor(
        index: Int,
        expectedType: String,
        expectedComponentType: Int,
        accessors: org.json.JSONArray
    ): org.json.JSONObject {
        if (index !in 0 until accessors.length()) throw BrainAssetException("The brain model references an invalid accessor.")
        val accessor = accessors.getJSONObject(index)
        if (accessor.getString("type") != expectedType ||
            accessor.getInt("componentType") != expectedComponentType ||
            accessor.optBoolean("normalized") ||
            accessor.has("sparse")
        ) {
            throw BrainAssetException("The brain model uses an unsupported accessor format.")
        }
        return accessor
    }

    private fun getView(
        accessor: org.json.JSONObject,
        views: org.json.JSONArray,
        binaryLength: Int,
        elementSize: Int
    ): Triple<org.json.JSONObject, Int, Int> {
        val viewIndex = accessor.getInt("bufferView")
        if (viewIndex !in 0 until views.length()) throw BrainAssetException("The brain model references an invalid buffer view.")
        val view = views.getJSONObject(viewIndex)
        val offset = view.optInt("byteOffset", 0) + accessor.optInt("byteOffset", 0)
        val stride = view.optInt("byteStride", elementSize)
        val count = accessor.getInt("count")
        val viewStart = view.optInt("byteOffset", 0)
        val viewEnd = viewStart + view.getInt("byteLength")
        val lastElementEnd = offset.toLong() + (count - 1L) * stride + elementSize
        if (view.getInt("buffer") != 0 || count < 0 || stride < elementSize ||
            offset < viewStart || lastElementEnd > viewEnd || viewEnd > binaryLength
        ) {
            throw BrainAssetException("The brain model contains an invalid accessor range.")
        }
        return Triple(view, offset, stride)
    }

    private fun nodeTransform(node: JSONObject): FloatArray {
        if (node.has("matrix")) {
            val values = node.getJSONArray("matrix")
            if (values.length() != 16) throw BrainAssetException("The brain model contains an invalid node transform.")
            return FloatArray(16) { values.getDouble(it).toFloat() }
        }
        val translation = vector3(node.optJSONArray("translation"), floatArrayOf(0f, 0f, 0f))
        val scale = vector3(node.optJSONArray("scale"), floatArrayOf(1f, 1f, 1f))
        val rotation = node.optJSONArray("rotation")
        val quaternion = if (rotation == null) floatArrayOf(0f, 0f, 0f, 1f) else {
            if (rotation.length() != 4) throw BrainAssetException("The brain model contains an invalid rotation.")
            FloatArray(4) { rotation.getDouble(it).toFloat() }
        }
        val (x, y, z, w) = quaternion
        val matrix = identityMatrix()
        matrix[0] = 1f - 2f * (y * y + z * z)
        matrix[1] = 2f * (x * y + z * w)
        matrix[2] = 2f * (x * z - y * w)
        matrix[4] = 2f * (x * y - z * w)
        matrix[5] = 1f - 2f * (x * x + z * z)
        matrix[6] = 2f * (y * z + x * w)
        matrix[8] = 2f * (x * z + y * w)
        matrix[9] = 2f * (y * z - x * w)
        matrix[10] = 1f - 2f * (x * x + y * y)
        for (index in 0..2) matrix[index] *= scale[0]
        for (index in 4..6) matrix[index] *= scale[1]
        for (index in 8..10) matrix[index] *= scale[2]
        matrix[12] = translation[0]
        matrix[13] = translation[1]
        matrix[14] = translation[2]
        return matrix
    }

    private fun vector3(values: org.json.JSONArray?, default: FloatArray): FloatArray {
        if (values == null) return default
        if (values.length() != 3) throw BrainAssetException("The brain model contains an invalid node vector.")
        return FloatArray(3) { values.getDouble(it).toFloat() }
    }

    private fun transformGeometry(positions: FloatArray, normals: FloatArray, matrix: FloatArray) {
        val normalMatrix = inverseTranspose3x3(matrix)
        var index = 0
        while (index < positions.size) {
            val x = positions[index]
            val y = positions[index + 1]
            val z = positions[index + 2]
            val w = matrix[3] * x + matrix[7] * y + matrix[11] * z + matrix[15]
            if (w == 0f || !w.isFinite()) {
                throw BrainAssetException("The brain model contains an invalid node transform.")
            }
            positions[index] = (matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12]) / w
            positions[index + 1] = (matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13]) / w
            positions[index + 2] = (matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14]) / w
            if (!positions[index].isFinite() || !positions[index + 1].isFinite() || !positions[index + 2].isFinite()) {
                throw BrainAssetException("The brain model contains invalid vertex coordinates.")
            }
            val nx = normals[index]
            val ny = normals[index + 1]
            val nz = normals[index + 2]
            val tx = normalMatrix[0] * nx + normalMatrix[1] * ny + normalMatrix[2] * nz
            val ty = normalMatrix[3] * nx + normalMatrix[4] * ny + normalMatrix[5] * nz
            val tz = normalMatrix[6] * nx + normalMatrix[7] * ny + normalMatrix[8] * nz
            val length = sqrt(tx * tx + ty * ty + tz * tz)
            if (length == 0f || !length.isFinite()) {
                throw BrainAssetException("The brain model contains an invalid normal.")
            }
            normals[index] = tx / length
            normals[index + 1] = ty / length
            normals[index + 2] = tz / length
            index += 3
        }
    }

    private fun inverseTranspose3x3(matrix: FloatArray): FloatArray {
        val a = matrix[0]
        val b = matrix[4]
        val c = matrix[8]
        val d = matrix[1]
        val e = matrix[5]
        val f = matrix[9]
        val g = matrix[2]
        val h = matrix[6]
        val i = matrix[10]
        val cofactors = floatArrayOf(
            e * i - f * h, f * g - d * i, d * h - e * g,
            c * h - b * i, a * i - c * g, b * g - a * h,
            b * f - c * e, c * d - a * f, a * e - b * d
        )
        val determinant = a * cofactors[0] + b * cofactors[1] + c * cofactors[2]
        if (kotlin.math.abs(determinant) < 1e-8f) {
            throw BrainAssetException("The brain model contains a singular node transform.")
        }
        for (index in cofactors.indices) cofactors[index] /= determinant
        return cofactors
    }

    private fun multiplyMatrices(left: FloatArray, right: FloatArray): FloatArray {
        val result = FloatArray(16)
        for (column in 0..3) {
            for (row in 0..3) {
                result[column * 4 + row] =
                    left[row] * right[column * 4] +
                        left[4 + row] * right[column * 4 + 1] +
                        left[8 + row] * right[column * 4 + 2] +
                        left[12 + row] * right[column * 4 + 3]
            }
        }
        return result
    }

    private fun identityMatrix() = floatArrayOf(
        1f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f,
        0f, 0f, 1f, 0f,
        0f, 0f, 0f, 1f
    )
}
