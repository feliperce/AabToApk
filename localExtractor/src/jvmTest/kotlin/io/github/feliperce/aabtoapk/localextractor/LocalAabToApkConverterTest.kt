package io.github.feliperce.aabtoapk.localextractor

import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LocalAabToApkConverterTest {

    @Test
    fun convertsRealDebugAabIntoValidAlignedAndV2SignedUniversalApk() = runTest {
        val aabFile = File("../androidApp/build/outputs/bundle/debug/androidApp-debug.aab")
        if (!aabFile.exists()) return@runTest

        val aabBytes = aabFile.readBytes()
        val result = LocalAabToApkConverter.convert(aabBytes)

        assertTrue(result.apkBytes.isNotEmpty(), "APK bytes should not be empty")
        assertTrue(result.convertedXmlCount > 10, "Should convert manifest and resource XML files")

        val outApk = File.createTempFile("wasm-poc-universal-", ".apk")
        outApk.deleteOnExit()
        outApk.writeBytes(result.apkBytes)

        val buildToolsDir = findBuildToolsDir() ?: return@runTest

        val badging = runTool(File(buildToolsDir, "aapt2").absolutePath, "dump", "badging", outApk.absolutePath)
        assertEquals(0, badging.first, "aapt2 dump badging failed:\n${badging.second}")
        assertTrue(
            badging.second.contains("package: name='io.github.feliperce.aabtoapk'"),
            "Badging missing package name:\n${badging.second}"
        )
        assertTrue(
            badging.second.contains("application-label:'AabToApk'"),
            "Badging missing resolved app label from resources.arsc:\n${badging.second}"
        )

        val xmlTree = runTool(
            File(buildToolsDir, "aapt2").absolutePath,
            "dump",
            "xmltree",
            outApk.absolutePath,
            "--file",
            "AndroidManifest.xml"
        )
        assertEquals(0, xmlTree.first, "aapt2 dump xmltree failed:\n${xmlTree.second}")

        val resources = runTool(File(buildToolsDir, "aapt2").absolutePath, "dump", "resources", outApk.absolutePath)
        assertEquals(0, resources.first, "aapt2 dump resources failed:\n${resources.second}")

        val aligned = runTool(File(buildToolsDir, "zipalign").absolutePath, "-c", "-v", "-P", "16", "4", outApk.absolutePath)
        assertEquals(0, aligned.first, "zipalign verification failed:\n${aligned.second}")
        assertTrue(!aligned.second.contains("BAD"), "native libs are not 16KB aligned:\n${aligned.second.lines().filter { "BAD" in it }}")

        val verified = runTool(
            File(buildToolsDir, "apksigner").absolutePath,
            "verify",
            "--verbose",
            "--print-certs",
            outApk.absolutePath
        )
        assertEquals(0, verified.first, "apksigner verify failed:\n${verified.second}")
        assertTrue(
            verified.second.contains("Verified using v2 scheme (APK Signature Scheme v2): true"),
            "APK v2 signature missing:\n${verified.second}"
        )
        assertTrue(
            badging.second.contains("launchable-activity: name='io.github.feliperce.aabtoapk.MainActivity'"),
            "Badging missing launchable activity:\n${badging.second}"
        )
    }

    @Test
    fun readsJksKeystoreAndSignsWithCustomKey() = runTest {
        val aabFile = File("../androidApp/build/outputs/bundle/debug/androidApp-debug.aab")
        if (!aabFile.exists()) return@runTest

        val tempDir = Files.createTempDirectory("jks-test").toFile()
        try {
            val jksFile = File(tempDir, "custom.jks")
            val gen = runTool(
                "keytool", "-genkeypair",
                "-keystore", jksFile.absolutePath,
                "-storetype", "JKS",
                "-storepass", "storePass123",
                "-keypass", "keyPass456",
                "-alias", "myReleaseKey",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-startdate", "2024/01/01",
                "-validity", "3650",
                "-dname", "CN=Custom Test,O=Test,C=US"
            )
            assertEquals(0, gen.first, "keytool failed:\n${gen.second}")

            val keyMaterial = KeystoreReader.readKey(
                keystoreBytes = jksFile.readBytes(),
                storePassword = "storePass123",
                alias = "myReleaseKey",
                keyPassword = "keyPass456"
            )
            assertEquals(KeyAlgorithm.RSA, keyMaterial.algorithm)

            val result = LocalAabToApkConverter.convert(aabFile.readBytes(), keyMaterial)
            val outApk = File(tempDir, "custom-signed.apk")
            outApk.writeBytes(result.apkBytes)

            val buildToolsDir = findBuildToolsDir() ?: return@runTest
            val verified = runTool(
                File(buildToolsDir, "apksigner").absolutePath,
                "verify",
                "--verbose",
                outApk.absolutePath
            )
            assertEquals(0, verified.first, "Custom JKS apksigner verify failed:\n${verified.second}")
            assertTrue(verified.second.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun readsModernPkcs12RsaAndEcKeystoresAndSignsApk() = runTest {
        val aabFile = File("../androidApp/build/outputs/bundle/debug/androidApp-debug.aab")
        if (!aabFile.exists()) return@runTest
        val aabBytes = aabFile.readBytes()
        val buildToolsDir = findBuildToolsDir() ?: return@runTest

        val tempDir = Files.createTempDirectory("p12-test").toFile()
        try {
            val rsaP12 = File(tempDir, "modern-rsa.p12")
            val genRsa = runTool(
                "keytool", "-genkeypair",
                "-keystore", rsaP12.absolutePath,
                "-storetype", "PKCS12",
                "-storepass", "p12Pass123",
                "-keypass", "p12Pass123",
                "-alias", "releaseRsa",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-startdate", "2024/01/01",
                "-validity", "3650",
                "-dname", "CN=Modern RSA,O=Test,C=US"
            )
            assertEquals(0, genRsa.first, "keytool RSA PKCS12 failed:\n${genRsa.second}")

            val rsaKey = KeystoreReader.readKey(rsaP12.readBytes(), "p12Pass123", "releaseRsa", "p12Pass123")
            assertEquals(KeyAlgorithm.RSA, rsaKey.algorithm)
            val rsaApk = File(tempDir, "rsa-p12.apk")
            rsaApk.writeBytes(LocalAabToApkConverter.convert(aabBytes, rsaKey).apkBytes)
            val rsaVerified = runTool(File(buildToolsDir, "apksigner").absolutePath, "verify", "--verbose", rsaApk.absolutePath)
            assertEquals(0, rsaVerified.first, "Modern RSA PKCS12 verify failed:\n${rsaVerified.second}")
            assertTrue(rsaVerified.second.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))

            val ecP12 = File(tempDir, "modern-ec.p12")
            val genEc = runTool(
                "keytool", "-genkeypair",
                "-keystore", ecP12.absolutePath,
                "-storetype", "PKCS12",
                "-storepass", "ecPass123",
                "-keypass", "ecPass123",
                "-alias", "releaseEc",
                "-keyalg", "EC",
                "-groupname", "secp256r1",
                "-startdate", "2024/01/01",
                "-validity", "3650",
                "-dname", "CN=Modern EC,O=Test,C=US"
            )
            assertEquals(0, genEc.first, "keytool EC PKCS12 failed:\n${genEc.second}")

            val ecKey = KeystoreReader.readKey(ecP12.readBytes(), "ecPass123", "releaseEc", "ecPass123")
            assertEquals(KeyAlgorithm.EC_P256, ecKey.algorithm)
            val ecApk = File(tempDir, "ec-p12.apk")
            ecApk.writeBytes(LocalAabToApkConverter.convert(aabBytes, ecKey).apkBytes)
            val ecVerified = runTool(File(buildToolsDir, "apksigner").absolutePath, "verify", "--verbose", ecApk.absolutePath)
            assertEquals(0, ecVerified.first, "Modern EC PKCS12 verify failed:\n${ecVerified.second}")
            assertTrue(ecVerified.second.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))

            val legacyP12 = File(tempDir, "legacy-3des-rc2.p12")
            val genLegacy = runTool(
                "keytool", "-genkeypair",
                "-J-Dkeystore.pkcs12.keyProtectionAlgorithm=PBEWithSHA1AndDESede",
                "-J-Dkeystore.pkcs12.certProtectionAlgorithm=PBEWithSHA1AndRC2_40",
                "-J-Dkeystore.pkcs12.macAlgorithm=HmacPBESHA1",
                "-keystore", legacyP12.absolutePath,
                "-storetype", "PKCS12",
                "-storepass", "legacyPass",
                "-keypass", "legacyPass",
                "-alias", "legacyKey",
                "-keyalg", "RSA",
                "-keysize", "2048",
                "-startdate", "2024/01/01",
                "-validity", "3650",
                "-dname", "CN=Legacy P12,O=Test,C=US"
            )
            assertEquals(0, genLegacy.first, "keytool Legacy PKCS12 failed:\n${genLegacy.second}")

            val legacyKey = KeystoreReader.readKey(legacyP12.readBytes(), "legacyPass", "legacyKey", "legacyPass")
            assertEquals(KeyAlgorithm.RSA, legacyKey.algorithm)
            val legacyApk = File(tempDir, "legacy-p12.apk")
            legacyApk.writeBytes(LocalAabToApkConverter.convert(aabBytes, legacyKey).apkBytes)
            val legacyVerified = runTool(File(buildToolsDir, "apksigner").absolutePath, "verify", "--verbose", legacyApk.absolutePath)
            assertEquals(0, legacyVerified.first, "Legacy 3DES/RC2 PKCS12 verify failed:\n${legacyVerified.second}")
            assertTrue(legacyVerified.second.contains("Verified using v2 scheme (APK Signature Scheme v2): true"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `rejects bundles that contain dynamic feature modules`() = runTest {
        val content = byteArrayOf(1, 2, 3)
        val writer = AlignedZipWriter(1024)
        listOf(
            "base/manifest/AndroidManifest.xml",
            "base/resources.pb",
            "feature_camera/manifest/AndroidManifest.xml"
        ).forEach { name ->
            writer.writeEntry(
                name = name,
                method = 0,
                crc32 = Crc32.compute(content),
                compressedBytes = content,
                uncompressedSize = content.size
            )
        }
        val archive = writer.finishBuffer()

        val error = assertFailsWith<IllegalArgumentException> {
            LocalAabToApkConverter.convert(archive.buffer.copyOf(archive.size))
        }

        assertTrue(error.message.orEmpty().contains("feature_camera"))
    }

    private fun findBuildToolsDir(): File? {
        val home = System.getProperty("user.home") ?: return null
        val root = File(home, "Android/Sdk/build-tools")
        if (!root.exists()) return null
        return root.listFiles()
            ?.filter { it.isDirectory && File(it, "aapt2").exists() && File(it, "apksigner").exists() }
            ?.maxByOrNull { it.name }
    }

    private fun runTool(vararg cmd: String): Pair<Int, String> {
        val process = ProcessBuilder(*cmd)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        return exitCode to output
    }
}
