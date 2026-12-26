package com.akira.island.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCommandTest {
    @Test fun rejectedTransportActionRetriesWithMediaKey() {
        val calls = mutableListOf<String>()
        dispatchMediaCommand(true, { calls += "transport"; error("Disconnected") }, { calls += "key"; true })
        assertEquals(listOf("transport", "key"), calls)
    }

    @Test fun handledMediaKeyDoesNotSendDuplicateTransportAction() {
        val calls = mutableListOf<String>()
        dispatchMediaCommand(false, { calls += "transport" }, { calls += "key"; true })
        assertEquals(listOf("key"), calls)
    }

    @Test fun unsupportedMediaKeyFallsBackToTransportAction() {
        val calls = mutableListOf<String>()
        dispatchMediaCommand(false, { calls += "transport" }, { calls += "key"; false })
        assertEquals(listOf("key", "transport"), calls)
    }

    @Test fun failedMediaKeyDispatchFallsBackToTransportAction() {
        val calls = mutableListOf<String>()
        dispatchMediaCommand(false, { calls += "transport" }, {
            calls += "key"
            error("Disconnected")
        })
        assertEquals(listOf("key", "transport"), calls)
    }

    @Test fun successfulTransportActionDoesNotSendDuplicateMediaKey() {
        val calls = mutableListOf<String>()
        dispatchMediaCommand(true, { calls += "transport" }, { calls += "key"; true })
        assertEquals(listOf("transport"), calls)
    }
}
