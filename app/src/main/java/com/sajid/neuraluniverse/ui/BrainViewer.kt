package com.sajid.neuraluniverse.ui

import android.content.Context
import android.content.res.AssetManager
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.sqrt

internal open class BrainSurfaceView(
    context: Context,
    onSelection: (String?) -> Unit,
    onModelStatus: (String?) -> Unit
) : GLSurfaceView(context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val renderer = BrainRenderer(
        context.assets,
        onSelection = { id -> mainHandler.post { onSelection(id) } },
        onModelStatus = { status -> mainHandler.post { onModelStatus(status) } }
    )
    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            renderer.zoom(detector.scaleFactor)
            return true
        }
    })
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var lastX = 0f
    private var lastY = 0f
    private var dragging = false
    private var multiTouchGesture = false
    private var gesturePan = false
    private var panMode = false

    init {
        setEGLContextClientVersion(2)
        setPreserveEGLContextOnPause(true)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
        setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    lastY = event.y
                    dragging = false
                    multiTouchGesture = false
                    gesturePan = panMode
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    multiTouchGesture = true
                    dragging = true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!multiTouchGesture && !scaleDetector.isInProgress && event.pointerCount == 1) {
                        val dx = event.x - lastX
                        val dy = event.y - lastY
                        if (!dragging && abs(dx) + abs(dy) > touchSlop) dragging = true
                        if (dragging) {
                            if (gesturePan) renderer.pan(dx, dy) else renderer.rotate(dx, dy)
                        }
                        lastX = event.x
                        lastY = event.y
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging && !multiTouchGesture && !scaleDetector.isInProgress) {
                        val tapX = event.x
                        val tapY = event.y
                        queueEvent { renderer.pick(tapX, tapY) }
                    }
                    dragging = false
                    multiTouchGesture = false
                }
                MotionEvent.ACTION_CANCEL -> {
                    dragging = false
                    multiTouchGesture = false
                }
            }
            true
        }
    }

    fun setPanMode(enabled: Boolean) {
        panMode = enabled
    }

    fun setInternalView(enabled: Boolean) {
        renderer.setInternalView(enabled)
    }

    fun resetCamera() {
        renderer.reset()
    }

    fun setView(viewName: String) {
        renderer.setView(viewName)
    }

    fun clearSelection() {
        renderer.select(null)
    }

    fun zoomBy(factor: Float) {
        renderer.zoom(factor)
    }
}

private class BrainRenderer(
    private val assets: AssetManager,
    private val onSelection: (String?) -> Unit,
    private val onModelStatus: (String?) -> Unit
) : GLSurfaceView.Renderer {
    private data class GpuMesh(
        val mesh: BrainMesh,
        val vertexBufferId: Int,
        val indexBufferId: Int
    )

    private var cpuMeshes: List<BrainMesh>? = null
    private var gpuMeshes: List<GpuMesh> = emptyList()
    private var program = 0
    @Volatile private var width = 1
    @Volatile private var height = 1
    @Volatile private var yaw = 0f
    @Volatile private var pitch = 0f
    @Volatile private var zoom = 1f
    @Volatile private var panX = 0f
    @Volatile private var panY = 0f
    @Volatile private var selected: String? = null
    @Volatile private var showInternal = false
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val viewModel = FloatArray(16)
    private val mvp = FloatArray(16)
    private var positionAttribute = -1
    private var normalAttribute = -1
    private var mvpUniform = -1
    private var modelUniform = -1
    private var colorUniform = -1
    private var selectedUniform = -1

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.027f, 0.055f, 0.09f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glFrontFace(GLES20.GL_CCW)
        program = createProgram()
        try {
            if (cpuMeshes == null) {
                cpuMeshes = BrainGlbLoader.load(assets.open("brain.glb"))
            }
            gpuMeshes = uploadMeshes(checkNotNull(cpuMeshes))
            onModelStatus(null)
        } catch (error: BrainAssetException) {
            gpuMeshes = emptyList()
            onModelStatus("The brain model could not be loaded: ${error.message}")
        } catch (error: IOException) {
            gpuMeshes = emptyList()
            onModelStatus("The brain model asset is unavailable: ${error.message}")
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width.coerceAtLeast(1)
        this.height = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, this.width, this.height)
        Matrix.perspectiveM(projection, 0, 36f, this.width.toFloat() / this.height, 0.1f, 10f)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        if (program == 0 || gpuMeshes.isEmpty()) return

        updateMatrices()
        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(mvpUniform, 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(modelUniform, 1, false, model, 0)
        GLES20.glEnableVertexAttribArray(positionAttribute)
        GLES20.glEnableVertexAttribArray(normalAttribute)
        for (gpu in gpuMeshes) {
            if (gpu.mesh.layer == BrainLayer.INTERNAL && !showInternal) continue
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, gpu.vertexBufferId)
            GLES20.glVertexAttribPointer(positionAttribute, 3, GLES20.GL_FLOAT, false, 24, 0)
            GLES20.glVertexAttribPointer(normalAttribute, 3, GLES20.GL_FLOAT, false, 24, 12)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, gpu.indexBufferId)
            val region = brainRegions.first { it.id == gpu.mesh.id }
            GLES20.glUniform4fv(colorUniform, 1, region.color, 0)
            GLES20.glUniform1f(selectedUniform, if (gpu.mesh.id == selected) 1f else 0f)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, gpu.mesh.indices.size, GLES20.GL_UNSIGNED_SHORT, 0)
        }
        GLES20.glDisableVertexAttribArray(positionAttribute)
        GLES20.glDisableVertexAttribArray(normalAttribute)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun rotate(dx: Float, dy: Float) {
        yaw = (yaw + dx * 0.55f) % 360f
        pitch = (pitch + dy * 0.55f).coerceIn(-180f, 180f)
    }

    fun pan(dx: Float, dy: Float) {
        panX = (panX + dx / height * 2f).coerceIn(-1.3f, 1.3f)
        panY = (panY - dy / height * 2f).coerceIn(-1.3f, 1.3f)
    }

    fun zoom(factor: Float) {
        if (factor.isFinite() && factor > 0f) zoom = (zoom * factor).coerceIn(0.65f, 2.8f)
    }

    fun reset() {
        yaw = 0f
        pitch = 0f
        zoom = 1f
        panX = 0f
        panY = 0f
        showInternal = false
        select(null)
    }

    fun setView(name: String) {
        when (name) {
            "front" -> { yaw = 0f; pitch = 0f }
            "back" -> { yaw = 180f; pitch = 0f }
            "left" -> { yaw = -90f; pitch = 0f }
            "right" -> { yaw = 90f; pitch = 0f }
            "top" -> { yaw = 0f; pitch = 90f }
            "bottom" -> { yaw = 0f; pitch = -90f }
            else -> throw IllegalArgumentException("Unknown brain camera view: $name")
        }
        panX = 0f
        panY = 0f
    }

    fun setInternalView(enabled: Boolean) {
        if (showInternal != enabled) select(null)
        showInternal = enabled
    }

    fun select(id: String?) {
        selected = id
        onSelection(id)
    }

    fun pick(x: Float, y: Float) {
        if (cpuMeshes == null || width <= 0 || height <= 0) {
            select(null)
            return
        }
        updateMatrices()
        val inverse = FloatArray(16)
        if (!Matrix.invertM(inverse, 0, mvp, 0)) {
            select(null)
            return
        }
        val ndcX = x * 2f / width - 1f
        val ndcY = 1f - y * 2f / height
        val near = unproject(inverse, ndcX, ndcY, -1f) ?: run { select(null); return }
        val far = unproject(inverse, ndcX, ndcY, 1f) ?: run { select(null); return }
        val dx = far[0] - near[0]
        val dy = far[1] - near[1]
        val dz = far[2] - near[2]
        val length = sqrt(dx * dx + dy * dy + dz * dz)
        if (length == 0f) {
            select(null)
            return
        }
        val direction = floatArrayOf(dx / length, dy / length, dz / length)
        select(pickBrainRegion(near, direction, checkNotNull(cpuMeshes), showInternal))
    }

    private fun unproject(inverse: FloatArray, x: Float, y: Float, z: Float): FloatArray? {
        val result = FloatArray(4)
        Matrix.multiplyMV(result, 0, inverse, 0, floatArrayOf(x, y, z, 1f), 0)
        if (abs(result[3]) < 1e-7f) return null
        return floatArrayOf(result[0] / result[3], result[1] / result[3], result[2] / result[3])
    }

    private fun updateMatrices() {
        Matrix.setLookAtM(view, 0, 0f, 0f, 3.15f / zoom, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, panX, panY, 0f)
        Matrix.rotateM(model, 0, pitch, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, yaw, 0f, 1f, 0f)
        Matrix.multiplyMM(viewModel, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, viewModel, 0)
    }

    private fun uploadMeshes(meshes: List<BrainMesh>): List<GpuMesh> {
        val uploaded = ArrayList<GpuMesh>(meshes.size)
        try {
            for (mesh in meshes) {
                val interleaved = ByteBuffer.allocateDirect(mesh.positions.size * 8)
                    .order(ByteOrder.nativeOrder())
                    .asFloatBuffer()
                for (index in mesh.positions.indices) {
                    interleaved.put(mesh.positions[index])
                    interleaved.put(mesh.normals[index])
                }
                interleaved.position(0)
                val indices = ByteBuffer.allocateDirect(mesh.indices.size * 2)
                    .order(ByteOrder.nativeOrder())
                    .asShortBuffer()
                    .put(mesh.indices)
                    .apply { position(0) }
                val buffers = IntArray(2)
                GLES20.glGenBuffers(2, buffers, 0)
                if (buffers.any { it == 0 }) {
                    GLES20.glDeleteBuffers(2, buffers, 0)
                    throw BrainAssetException("OpenGL could not allocate brain mesh buffers.")
                }
                uploaded.add(GpuMesh(mesh, buffers[0], buffers[1]))
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffers[0])
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, interleaved.capacity() * 4, interleaved, GLES20.GL_STATIC_DRAW)
                GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, buffers[1])
                GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.capacity() * 2, indices, GLES20.GL_STATIC_DRAW)
                val glError = GLES20.glGetError()
                if (glError != GLES20.GL_NO_ERROR) {
                    throw BrainAssetException("OpenGL could not upload a brain mesh (error $glError).")
                }
            }
        } catch (error: BrainAssetException) {
            val allocated = uploaded.flatMap { listOf(it.vertexBufferId, it.indexBufferId) }.toIntArray()
            if (allocated.isNotEmpty()) GLES20.glDeleteBuffers(allocated.size, allocated, 0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
            throw error
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        return uploaded
    }

    private fun createProgram(): Int {
        val vertexShader = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying float vShade;
            void main() {
                vec3 normal = normalize(mat3(uModel) * aNormal);
                vShade = 0.42 + 0.58 * max(dot(normal, normalize(vec3(-0.4, 0.7, 0.8))), 0.0);
                gl_Position = uMvp * vec4(aPosition, 1.0);
            }
        """.trimIndent()
        val fragmentShader = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uSelected;
            varying float vShade;
            void main() {
                vec3 color = mix(uColor.rgb, vec3(0.22, 0.90, 1.0), uSelected * 0.72);
                gl_FragColor = vec4(color * vShade, uColor.a);
            }
        """.trimIndent()
        val vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexShader)
        val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
        val linkedProgram = GLES20.glCreateProgram()
        if (linkedProgram == 0) throw BrainAssetException("OpenGL could not create the brain viewer program.")
        GLES20.glAttachShader(linkedProgram, vertex)
        GLES20.glAttachShader(linkedProgram, fragment)
        GLES20.glLinkProgram(linkedProgram)
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        val status = IntArray(1)
        GLES20.glGetProgramiv(linkedProgram, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] != GLES20.GL_TRUE) {
            val message = GLES20.glGetProgramInfoLog(linkedProgram)
            GLES20.glDeleteProgram(linkedProgram)
            throw BrainAssetException("The brain viewer shader could not be linked: $message")
        }
        positionAttribute = GLES20.glGetAttribLocation(linkedProgram, "aPosition")
        normalAttribute = GLES20.glGetAttribLocation(linkedProgram, "aNormal")
        mvpUniform = GLES20.glGetUniformLocation(linkedProgram, "uMvp")
        modelUniform = GLES20.glGetUniformLocation(linkedProgram, "uModel")
        colorUniform = GLES20.glGetUniformLocation(linkedProgram, "uColor")
        selectedUniform = GLES20.glGetUniformLocation(linkedProgram, "uSelected")
        return linkedProgram
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) throw BrainAssetException("OpenGL could not create a brain viewer shader.")
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != GLES20.GL_TRUE) {
            val message = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw BrainAssetException("The brain viewer shader could not be compiled: $message")
        }
        return shader
    }
}

@Composable
internal fun BrainViewer(
    modifier: Modifier = Modifier,
    onReady: (BrainControls) -> Unit,
    onSelection: (String?) -> Unit,
    onModelStatus: (String?) -> Unit
) {
    val controls = remember { mutableStateOf<BrainControls?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    AndroidView(
        modifier = modifier,
        factory = { context ->
            BrainControls(context, onSelection, onModelStatus).also {
                controls.value = it
                onReady(it)
            }
        },
        update = {}
    )
    DisposableEffect(lifecycleOwner, controls.value) {
        val current = controls.value
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> current?.resume()
                Lifecycle.Event.ON_PAUSE -> current?.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            current?.pause()
        }
    }
}

internal class BrainControls(
    context: Context,
    onSelection: (String?) -> Unit,
    onModelStatus: (String?) -> Unit
) : BrainSurfaceView(context, onSelection, onModelStatus) {
    internal fun pause() {
        onPause()
    }

    internal fun resume() {
        onResume()
    }

    fun reset() {
        resetCamera()
    }
}
