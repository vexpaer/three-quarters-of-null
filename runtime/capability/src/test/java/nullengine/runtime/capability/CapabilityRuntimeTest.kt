package nullengine.runtime.capability

import kotlinx.coroutines.runBlocking
import nullengine.core.model.capability.CapabilityRequest
import nullengine.core.model.id.CapabilityId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityRuntimeTest {

    @Test
    fun testStorageCapabilityProvider() = runBlocking {
        val provider = StorageCapabilityProvider()

        val writeReq = CapabilityRequest(
            capabilityId = provider.declaration.id,
            method = "write",
            requesterId = "test_pkg",
            params = mapOf("path" to "notes/daily.txt", "content" to "Hello World")
        )
        val writeRes = provider.execute(writeReq)
        assertTrue(writeRes.success)

        val readReq = CapabilityRequest(
            capabilityId = provider.declaration.id,
            method = "read",
            requesterId = "test_pkg",
            params = mapOf("path" to "notes/daily.txt")
        )
        val readRes = provider.execute(readReq)
        assertTrue(readRes.success)
        assertEquals("Hello World", readRes.data["content"])
    }

    @Test
    fun testCapabilityRegistryAndStubs() = runBlocking {
        val registry = CapabilityRegistry()

        val storageProvider = registry.getProvider(CapabilityId("system.storage"))
        assertNotNull(storageProvider)
        assertTrue(storageProvider!!.isAvailable())

        val stubProvider = registry.getProvider(CapabilityId("health.connect"))
        assertNotNull(stubProvider)
        assertFalse(stubProvider!!.isAvailable())

        val stubReq = CapabilityRequest(
            capabilityId = CapabilityId("health.connect"),
            method = "execute",
            requesterId = "test"
        )
        val stubRes = stubProvider.execute(stubReq)
        assertFalse(stubRes.success)
    }

    @Test
    fun testCapabilityActionHandler() = runBlocking {
        val registry = CapabilityRegistry()
        val handler = nullengine.runtime.capability.action.CapabilityActionHandler(registry)
        val dispatcher = nullengine.core.model.action.ActionDispatcher(listOf(handler))

        val action = nullengine.core.model.ui.ActionContract(
            type = "capability.call",
            target = "system.notification",
            payload = mapOf("method" to "post", "title" to "Hydration Alert")
        )
        val result = dispatcher.dispatch(action)
        assertTrue(result.success)
        assertEquals("posted", result.data["status"])
    }
}
