package io.github.feliperce.aabtoapk.localextractor

object KeystoreReader {
    private const val JKS_MAGIC = 0xFEEDFEED.toInt()

    fun readKey(
        keystoreBytes: ByteArray,
        storePassword: String,
        alias: String,
        keyPassword: String
    ): SigningKeyMaterial {
        if (keystoreBytes.size < 4) {
            throw IllegalArgumentException("Invalid keystore file")
        }
        val magic = ((keystoreBytes[0].toInt() and 0xFF) shl 24) or
            ((keystoreBytes[1].toInt() and 0xFF) shl 16) or
            ((keystoreBytes[2].toInt() and 0xFF) shl 8) or
            (keystoreBytes[3].toInt() and 0xFF)

        return when {
            magic == JKS_MAGIC -> JksKeystoreReader.readKey(
                jksBytes = keystoreBytes,
                storePassword = storePassword,
                alias = alias,
                keyPassword = keyPassword
            )
            keystoreBytes[0] == 0x30.toByte() -> Pkcs12KeystoreReader.readKey(
                p12Bytes = keystoreBytes,
                storePassword = storePassword,
                alias = alias,
                keyPassword = keyPassword
            )
            else -> throw IllegalArgumentException("Unsupported keystore format (expected JKS or PKCS#12)")
        }
    }
}
