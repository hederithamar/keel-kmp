package dev.keel.foundation.notifications

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.testing.FakeFirestore
import dev.keel.foundation.testing.FakeSession
import dev.keel.foundation.testing.MemoryDeviceStore
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PushDevicesTest {
    private val store = FakeFirestore()
    private val settings = MemoryDeviceStore()
    private val topics = object : RemoteTopics {
        var forgotten = 0
        override val supported = true
        override fun subscribe(topic: String) = Unit
        override fun unsubscribe(topic: String) = Unit
        override fun forgetToken() { forgotten++ }
    }
    private val devices = PushDevices(FakeSession(), topics, store.rest, settings)

    @Test
    fun saveTheTokenOnceUnderThisInstallation() = runTest {
        devices.sync("ana", "tok-1")
        val id = settings.getStringOrNull(PushDevices.KEY_DEVICE)!!
        val fields = store.fields("users/ana/devices/$id")!!
        assertEquals("tok-1", fields.string("token"))
        assertEquals(pushPlatform, fields.string("platform"))
        assertEquals(AppLanguage.tag, fields.string("language"), "the server speaks to it in its language")
        assertEquals(listOf("updatedAt"), store.writes.single().transforms)

        devices.sync("ana", "tok-1")
        assertEquals(1, store.writes.size, "without changes it is not written again")

        devices.sync("ana", "tok-2")
        assertEquals("tok-2", store.fields("users/ana/devices/$id")?.string("token"), "the new token goes to the same document")
    }

    @Test
    fun signingOutForgetsTheToken() = runTest {
        devices.sync("ana", "tok-1")
        devices.sync(null, "tok-1")
        assertEquals(1, topics.forgotten)
        assertNull(settings.getStringOrNull(PushDevices.KEY_SAVED))
        devices.sync(null, null)
        assertEquals(1, topics.forgotten, "with nothing saved there is nothing to forget")
    }

    @Test
    fun aFailedWriteIsRetriedLater() = runTest {
        store.denyWrites = io.ktor.http.HttpStatusCode.ServiceUnavailable
        devices.sync("ana", "tok-1")
        assertNull(settings.getStringOrNull(PushDevices.KEY_SAVED))
        store.denyWrites = null
        devices.sync("ana", "tok-1")
        assertTrue(store.documents.keys.any { it.startsWith("users/ana/devices/") })
    }

    @Test
    fun deviceIdsAreTwentyLettersOrDigits() {
        val id = PushDevices.newDeviceId()
        assertTrue(Regex("[a-z0-9]{20}").matches(id), id)
    }
}
