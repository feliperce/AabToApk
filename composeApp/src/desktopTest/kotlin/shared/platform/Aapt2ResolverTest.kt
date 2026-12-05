package shared.platform

import utils.getUserDataDirPath
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class Aapt2ResolverTest {

    private val resourcesProperty = "compose.application.resources.dir"
    private val previousResourcesDir: String? = System.getProperty(resourcesProperty)
    private val cleanup = mutableListOf<File>()

    @AfterTest
    fun tearDown() {
        if (previousResourcesDir == null) {
            System.clearProperty(resourcesProperty)
        } else {
            System.setProperty(resourcesProperty, previousResourcesDir)
        }
        cleanup.forEach { it.deleteRecursively() }
    }

    private fun isWindows(): Boolean =
        System.getProperty("os.name").orEmpty().lowercase().contains("win")

    private fun fakeAapt2(dir: File, exitCode: Int, marker: String): File {
        val file = File(dir, "aapt2")
        file.writeText("#!/bin/sh\n# $marker\nexit $exitCode\n")
        file.setExecutable(true, false)
        return file
    }

    @Test
    fun `custom build tools directory takes precedence`() {
        if (isWindows()) return
        val customDir = createTempDirectory("aapt2-custom").toFile().also { cleanup += it }
        val fake = fakeAapt2(customDir, exitCode = 0, marker = "custom")

        val info = resolveAapt2(customDir.absolutePath)

        assertEquals(Aapt2Source.CUSTOM, info.source)
        assertEquals(fake.absolutePath, info.executablePath)
        assertTrue(info.isAvailable)
    }

    @Test
    fun `custom directory with a broken aapt2 is ignored`() {
        if (isWindows()) return
        val customDir = createTempDirectory("aapt2-broken").toFile().also { cleanup += it }
        fakeAapt2(customDir, exitCode = 3, marker = "broken")

        val info = resolveAapt2(customDir.absolutePath)

        assertNotEquals(Aapt2Source.CUSTOM, info.source)
    }

    @Test
    fun `embedded aapt2 is extracted once and made executable`() {
        if (isWindows()) return
        val resourcesDir = createTempDirectory("aapt2-resources").toFile().also { cleanup += it }
        val marker = "embedded-" + "x".repeat(37)
        val embedded = fakeAapt2(resourcesDir, exitCode = 0, marker = marker)
        embedded.setExecutable(false, false)
        System.setProperty(resourcesProperty, resourcesDir.absolutePath)
        val extractedDir = File(getUserDataDirPath(), "tools/aapt2-${embedded.length()}")
        cleanup += extractedDir

        val first = resolveAapt2("")
        val second = resolveAapt2("")

        assertEquals(Aapt2Source.EMBEDDED, first.source)
        assertEquals(first.executablePath, second.executablePath)
        assertTrue(File(first.executablePath).canExecute())
        assertTrue(first.executablePath.startsWith(extractedDir.absolutePath))
        assertFalse(first.executablePath.startsWith(resourcesDir.absolutePath))
    }

    @Test
    fun `resolveOutputDirectory uses custom path or a default`() {
        assertEquals("/tmp/custom-out", resolveOutputDirectory("/tmp/custom-out"))
        assertTrue(resolveOutputDirectory("").endsWith("AabToApk"))
    }
}
