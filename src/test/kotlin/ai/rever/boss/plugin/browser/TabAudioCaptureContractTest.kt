package ai.rever.boss.plugin.browser

import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What an older host, a careless caller and a log line may each rely on.
 *
 * Reflection for the interface members, for the reason [PageEventScriptContractTest] gives.
 */
class TabAudioCaptureContractTest {
    private fun member(name: String) = BrowserService::class.java.methods.filter { it.name == name }

    @Test
    fun `a host that predates capture says so instead of throwing`() {
        // A plugin that finds no capture falls back to live captions. AbstractMethodError at
        // either member would end the meeting instead.
        for (name in listOf("getSupportsTabAudioCapture", "startTabAudioCapture")) {
            val found = member(name)
            assertTrue(found.isNotEmpty(), "$name is gone from BrowserService")
            assertTrue(found.none { Modifier.isAbstract(it.modifiers) }, "$name has no default body")
        }
    }

    @Test
    fun `recording a tab is off unless the plugin asked for it when creating the browser`() {
        assertFalse(BrowserConfig(url = "about:blank").allowTabAudioCapture)
    }

    @Test
    fun `the option did not change the constructor older plugins were built against`() {
        val public = BrowserConfig::class.java.constructors.filterNot { it.isSynthetic }
        assertTrue(public.any { it.parameterCount == 7 }, "BrowserConfig's seven-argument constructor is gone")
        assertTrue(public.none { it.parameterCount > 7 }, "an option was added to BrowserConfig's constructor")
    }

    @Test
    fun `printing a chunk or a block never prints audio`() {
        val block = TabAudioBlock(second = 3, pcm = byteArrayOf(11, 22, 33, 44))
        assertEquals("TabAudioBlock(second=3, bytes=4)", block.toString())
        assertEquals("TabAudioChunk(blocks=1)", TabAudioChunk(1L, 1, listOf(block)).toString())
    }

    @Test
    fun `the sample rate is what already-built consumers compiled in`() {
        assertEquals(16_000, TAB_AUDIO_SAMPLE_RATE)
    }
}
