package com.sajid.neuraluniverse.ui

import com.sajid.neuraluniverse.data.structures
import java.io.ByteArrayInputStream
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrainModelTest {
    @Test
    fun bundledGlbLoadsEverySelectableRegionAndMapsToAnatomyContent() {
        val meshes = BrainGlbLoader.load(File("src/main/assets/brain.glb").inputStream())
        val modelIds = meshes.map { it.id }.toSet()
        val regionIds = brainRegions.map { it.id }.toSet()
        val anatomyIds = structures.map { it.id }.toSet()

        assertEquals(15, regionIds.size)
        assertEquals(regionIds, modelIds)
        assertTrue(modelIds.all { it in anatomyIds })
        for (id in regionIds) {
            val structure = structures.single { it.id == id }
            assertTrue(structure.location.isNotBlank())
            assertTrue(structure.function.isNotBlank())
            assertTrue(structure.relationships.isNotBlank())
            assertTrue(structure.connections.isNotBlank())
            assertTrue(structure.reference.isNotBlank())
        }
        assertTrue(meshes.all { mesh ->
            mesh.indices.isNotEmpty() &&
                mesh.indices.size % 3 == 0 &&
                mesh.positions.size == mesh.normals.size &&
                mesh.positions.all(Float::isFinite) &&
                mesh.normals.all(Float::isFinite)
        })
    }

    @Test
    fun rayPickingChoosesNearestVisibleMeshAndRespectsInternalLayer() {
        val surface = triangle("frontal", BrainLayer.SURFACE, z = 1f)
        val deep = triangle("thalamus", BrainLayer.INTERNAL, z = 0f)
        val origin = floatArrayOf(0f, 0f, 2f)
        val direction = floatArrayOf(0f, 0f, -1f)

        assertEquals("frontal", pickBrainRegion(origin, direction, listOf(surface, deep), showInternal = true))
        assertNull(pickBrainRegion(origin, direction, listOf(deep), showInternal = false))
        assertEquals("thalamus", pickBrainRegion(origin, direction, listOf(deep), showInternal = true))
    }

    @Test
    fun rayMissDoesNotSelectARegion() {
        val mesh = triangle("frontal", BrainLayer.SURFACE, z = 0f)

        assertNull(
            pickBrainRegion(
                floatArrayOf(3f, 3f, 2f),
                floatArrayOf(0f, 0f, -1f),
                listOf(mesh),
                showInternal = false
            )
        )
    }

    @Test
    fun truncatedModelFailsWithAnExplicitAssetError() {
        try {
            BrainGlbLoader.load(ByteArrayInputStream(byteArrayOf()))
            throw AssertionError("Expected the invalid GLB to be rejected.")
        } catch (error: BrainAssetException) {
            assertNotNull(error.message)
            assertFalse(error.message.isNullOrBlank())
        }
    }

    private fun triangle(id: String, layer: BrainLayer, z: Float) = BrainMesh(
        id = id,
        layer = layer,
        positions = floatArrayOf(-1f, -1f, z, 1f, -1f, z, 0f, 1f, z),
        normals = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f),
        indices = shortArrayOf(0, 1, 2)
    )
}
