package shared.platform

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import data.local.db.ExtractorDatabase
import data.local.db.getRoomDatabase
import data.local.entity.ExtractionHistoryEntity
import io.github.feliperce.aabtoapk.utils.extractor.AdbDeviceState
import io.github.feliperce.aabtoapk.utils.extractor.AdbDevices
import io.github.feliperce.aabtoapk.utils.extractor.ApkInstall
import io.github.feliperce.aabtoapk.utils.extractor.ErrorMsg
import io.github.feliperce.aabtoapk.utils.extractor.ErrorType
import io.github.feliperce.aabtoapk.utils.platform.execAndCapture
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesktopToolsTest {

    @Test
    fun `validateSettingsPaths detects missing and present binaries`() {
        val tempRoot = createTempDirectory("aabtoapk-sdk-test").toFile()
        try {
            val platformTools = File(tempRoot, "platform-tools").apply { mkdirs() }
            val buildTools = File(tempRoot, "build-tools/35.0.0").apply { mkdirs() }
            val outputDir = File(tempRoot, "output")

            val missingValidation = validateSettingsPaths(
                adbPath = platformTools.absolutePath,
                buildToolsPath = buildTools.absolutePath,
                outputPath = outputDir.absolutePath
            )
            assertFalse(missingValidation.isAdbValid)
            assertFalse(missingValidation.isBuildToolsValid)
            assertTrue(missingValidation.isOutputValid)
            assertFalse(missingValidation.isAllValid)

            val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
            val ext = if (isWindows) ".exe" else ""
            File(platformTools, "adb$ext").writeText("")
            File(buildTools, "aapt2$ext").writeText("")

            val validValidation = validateSettingsPaths(
                adbPath = platformTools.absolutePath,
                buildToolsPath = buildTools.absolutePath,
                outputPath = outputDir.absolutePath
            )
            assertTrue(validValidation.isAdbValid)
            assertTrue(validValidation.isBuildToolsValid)
            assertTrue(validValidation.isOutputValid)
            assertTrue(validValidation.isAllValid)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `execAndCapture captures stdout and exit code`() = runTest {
        val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
        val command = if (isWindows) {
            listOf("cmd", "/c", "echo hello-capture")
        } else {
            listOf("sh", "-c", "echo hello-capture")
        }

        val result = execAndCapture(command)
        assertEquals(0, result.exitCode)
        assertTrue(result.output.contains("hello-capture"))
    }

    @Test
    fun `apkInstall passes -s and -r flags and reports stderr on non-zero exit`() = runTest {
        val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
        if (isWindows) return@runTest

        val tempDir = createTempDirectory("aabtoapk-adb-test").toFile()
        try {
            val argsLog = File(tempDir, "args.txt")
            val fakeAdb = File(tempDir, "adb")
            fakeAdb.writeText(
                "#!/bin/sh\n" +
                    "printf '%s' \"\$*\" > \"${argsLog.absolutePath}\"\n" +
                    "echo 'adb: no devices/emulators found' >&2\n" +
                    "exit 1\n"
            )
            fakeAdb.setExecutable(true)

            var succeeded = false
            var capturedError: ErrorMsg? = null

            ApkInstall(tempDir.absolutePath).installApk(
                apkPath = "/tmp/sample.apk",
                deviceId = "emulator-5554",
                onSuccess = { succeeded = true },
                onFailure = { capturedError = it }
            )

            assertFalse(succeeded)
            val error = assertNotNull(capturedError)
            assertEquals(ErrorType.INSTALL_APK_ERROR, error.type)
            assertTrue(error.detail.orEmpty().contains("no devices/emulators found"))
            assertEquals("-s emulator-5554 install -r /tmp/sample.apk", argsLog.readText())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `parseAdbDevicesOutput handles online unauthorized offline and daemon lines`() {
        val sample = """
            * daemon not running; starting now at tcp:5037
            * daemon started successfully
            List of devices attached
            emulator-5554          device product:sdk_gphone64_x86_64 model:Pixel_8_API_35 device:emu64xa transport_id:1
            R58M1234567            unauthorized usb:1-2 transport_id:2
            192.168.1.50:5555      offline transport_id:3
        """.trimIndent()

        val devices = AdbDevices.parseAdbDevicesOutput(sample)
        assertEquals(3, devices.size)

        assertEquals("emulator-5554", devices[0].serial)
        assertEquals(AdbDeviceState.DEVICE, devices[0].state)
        assertEquals("Pixel 8 API 35", devices[0].displayName)
        assertTrue(devices[0].isReady)

        assertEquals("R58M1234567", devices[1].serial)
        assertEquals(AdbDeviceState.UNAUTHORIZED, devices[1].state)
        assertEquals("R58M1234567", devices[1].displayName)
        assertFalse(devices[1].isReady)

        assertEquals("192.168.1.50:5555", devices[2].serial)
        assertEquals(AdbDeviceState.OFFLINE, devices[2].state)
        assertFalse(devices[2].isReady)
    }

    @Test
    fun `room migration from v1 to v2 preserves keystores and supports extraction history`() = runTest {
        val tempDir = createTempDirectory("aabtoapk-room-test").toFile()
        val dbFile = File(tempDir, "extractor-test.db")
        try {
            val driver = BundledSQLiteDriver()
            val v1Connection = driver.open(dbFile.absolutePath)
            try {
                v1Connection.execSQL(
                    "CREATE TABLE IF NOT EXISTS `Keystore` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "`name` TEXT NOT NULL, " +
                        "`path` TEXT NOT NULL, " +
                        "`password` TEXT NOT NULL, " +
                        "`key_alias` TEXT NOT NULL, " +
                        "`key_password` TEXT NOT NULL)"
                )
                v1Connection.execSQL(
                    "INSERT INTO `Keystore` (`name`, `path`, `password`, `key_alias`, `key_password`) " +
                        "VALUES ('prod', '/tmp/prod.jks', 'secret', 'alias', 'keysecret')"
                )
                v1Connection.execSQL("PRAGMA user_version = 1")
            } finally {
                v1Connection.close()
            }

            val db = getRoomDatabase(
                Room.databaseBuilder<ExtractorDatabase>(name = dbFile.absolutePath)
            )
            try {
                val keystores = db.extractorDao().getAll().first()
                assertEquals(1, keystores.size)
                assertEquals("prod", keystores[0].name)

                val historyDao = db.extractionHistoryDao()
                val firstId = historyDao.insert(
                    ExtractionHistoryEntity(
                        aabName = "older.aab",
                        outputPath = "/tmp/older.apks",
                        format = "APKS",
                        usedDebugKeystore = true,
                        createdAt = 1000L
                    )
                )
                historyDao.insert(
                    ExtractionHistoryEntity(
                        aabName = "newer.aab",
                        outputPath = "/tmp/newer-(universal).apk",
                        format = "UNIVERSAL_APK",
                        usedDebugKeystore = false,
                        createdAt = 2000L
                    )
                )

                val recent = historyDao.getRecent().first()
                assertEquals(2, recent.size)
                assertEquals("newer.aab", recent[0].aabName)
                assertEquals("older.aab", recent[1].aabName)

                historyDao.deleteById(firstId)
                assertEquals(1, historyDao.getRecent().first().size)

                historyDao.clearAll()
                assertTrue(historyDao.getRecent().first().isEmpty())
            } finally {
                db.close()
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
