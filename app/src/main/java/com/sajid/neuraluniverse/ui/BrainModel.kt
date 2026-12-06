package com.sajid.neuraluniverse.ui

internal enum class BrainLayer {
    SURFACE,
    INTERNAL
}

internal data class BrainRegion(
    val id: String,
    val layer: BrainLayer,
    val color: FloatArray
)

internal val brainRegions = listOf(
    BrainRegion("frontal", BrainLayer.SURFACE, floatArrayOf(0.20f, 0.58f, 0.88f, 1f)),
    BrainRegion("parietal", BrainLayer.SURFACE, floatArrayOf(0.30f, 0.76f, 0.76f, 1f)),
    BrainRegion("temporal", BrainLayer.SURFACE, floatArrayOf(0.82f, 0.55f, 0.31f, 1f)),
    BrainRegion("occipital", BrainLayer.SURFACE, floatArrayOf(0.59f, 0.46f, 0.83f, 1f)),
    BrainRegion("insula", BrainLayer.INTERNAL, floatArrayOf(0.30f, 0.72f, 0.66f, 1f)),
    BrainRegion("cerebellum", BrainLayer.SURFACE, floatArrayOf(0.82f, 0.48f, 0.49f, 1f)),
    BrainRegion("midbrain", BrainLayer.INTERNAL, floatArrayOf(0.83f, 0.67f, 0.36f, 1f)),
    BrainRegion("pons", BrainLayer.INTERNAL, floatArrayOf(0.82f, 0.43f, 0.38f, 1f)),
    BrainRegion("medulla", BrainLayer.INTERNAL, floatArrayOf(0.70f, 0.48f, 0.38f, 1f)),
    BrainRegion("thalamus", BrainLayer.INTERNAL, floatArrayOf(0.35f, 0.67f, 0.91f, 1f)),
    BrainRegion("hypothalamus", BrainLayer.INTERNAL, floatArrayOf(0.72f, 0.55f, 0.83f, 1f)),
    BrainRegion("hippocampus", BrainLayer.INTERNAL, floatArrayOf(0.82f, 0.72f, 0.34f, 1f)),
    BrainRegion("amygdala", BrainLayer.INTERNAL, floatArrayOf(0.85f, 0.46f, 0.59f, 1f)),
    BrainRegion("corpus-callosum", BrainLayer.INTERNAL, floatArrayOf(0.82f, 0.78f, 0.65f, 1f)),
    BrainRegion("basal-ganglia", BrainLayer.INTERNAL, floatArrayOf(0.43f, 0.72f, 0.48f, 1f))
)

internal data class BrainMesh(
    val id: String,
    val layer: BrainLayer,
    val positions: FloatArray,
    val normals: FloatArray,
    val indices: ShortArray,
    val bounds: BrainBounds = BrainBounds.from(positions)
)

internal data class BrainBounds(
    val minimum: FloatArray,
    val maximum: FloatArray
) {
    companion object {
        fun from(positions: FloatArray): BrainBounds {
            require(positions.size >= 3 && positions.size % 3 == 0)
            val minimum = floatArrayOf(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            val maximum = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
            var index = 0
            while (index < positions.size) {
                for (axis in 0..2) {
                    minimum[axis] = minOf(minimum[axis], positions[index + axis])
                    maximum[axis] = maxOf(maximum[axis], positions[index + axis])
                }
                index += 3
            }
            return BrainBounds(minimum, maximum)
        }
    }
}

internal fun pickBrainRegion(
    origin: FloatArray,
    direction: FloatArray,
    meshes: List<BrainMesh>,
    showInternal: Boolean
): String? {
    var closestDistance = Float.POSITIVE_INFINITY
    var closestId: String? = null
    for (mesh in meshes) {
        if (mesh.layer == BrainLayer.INTERNAL && !showInternal) continue
        if (!rayIntersectsBounds(origin, direction, mesh.bounds)) continue
        var index = 0
        while (index + 2 < mesh.indices.size) {
            val a = (mesh.indices[index].toInt() and 0xffff) * 3
            val b = (mesh.indices[index + 1].toInt() and 0xffff) * 3
            val c = (mesh.indices[index + 2].toInt() and 0xffff) * 3
            val distance = rayTriangleDistance(origin, direction, mesh.positions, a, b, c)
            if (distance != null && distance < closestDistance) {
                closestDistance = distance
                closestId = mesh.id
            }
            index += 3
        }
    }
    return closestId
}

private fun rayIntersectsBounds(origin: FloatArray, direction: FloatArray, bounds: BrainBounds): Boolean {
    var near = 0f
    var far = Float.POSITIVE_INFINITY
    for (axis in 0..2) {
        if (kotlin.math.abs(direction[axis]) < 1e-8f) {
            if (origin[axis] < bounds.minimum[axis] || origin[axis] > bounds.maximum[axis]) return false
        } else {
            val first = (bounds.minimum[axis] - origin[axis]) / direction[axis]
            val second = (bounds.maximum[axis] - origin[axis]) / direction[axis]
            near = maxOf(near, minOf(first, second))
            far = minOf(far, maxOf(first, second))
            if (far < near) return false
        }
    }
    return far >= near
}

private fun rayTriangleDistance(
    origin: FloatArray,
    direction: FloatArray,
    positions: FloatArray,
    a: Int,
    b: Int,
    c: Int
): Float? {
    val edge1X = positions[b] - positions[a]
    val edge1Y = positions[b + 1] - positions[a + 1]
    val edge1Z = positions[b + 2] - positions[a + 2]
    val edge2X = positions[c] - positions[a]
    val edge2Y = positions[c + 1] - positions[a + 1]
    val edge2Z = positions[c + 2] - positions[a + 2]
    val crossX = direction[1] * edge2Z - direction[2] * edge2Y
    val crossY = direction[2] * edge2X - direction[0] * edge2Z
    val crossZ = direction[0] * edge2Y - direction[1] * edge2X
    val determinant = edge1X * crossX + edge1Y * crossY + edge1Z * crossZ
    if (kotlin.math.abs(determinant) < 1e-7f) return null

    val inverseDeterminant = 1f / determinant
    val offsetX = origin[0] - positions[a]
    val offsetY = origin[1] - positions[a + 1]
    val offsetZ = origin[2] - positions[a + 2]
    val u = (offsetX * crossX + offsetY * crossY + offsetZ * crossZ) * inverseDeterminant
    if (u < 0f || u > 1f) return null

    val qX = offsetY * edge1Z - offsetZ * edge1Y
    val qY = offsetZ * edge1X - offsetX * edge1Z
    val qZ = offsetX * edge1Y - offsetY * edge1X
    val v = (direction[0] * qX + direction[1] * qY + direction[2] * qZ) * inverseDeterminant
    if (v < 0f || u + v > 1f) return null

    val distance = (edge2X * qX + edge2Y * qY + edge2Z * qZ) * inverseDeterminant
    return distance.takeIf { it >= 0f }
}
