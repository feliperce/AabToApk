package io.github.feliperce.aabtoapk.localextractor

enum class KeyAlgorithm {
    RSA,
    EC_P256
}

data class SigningKeyMaterial(
    val algorithm: KeyAlgorithm,
    val privateKeyPkcs8: ByteArray,
    val publicKeySpki: ByteArray,
    val certificateChainX509: List<ByteArray>
)

object DebugSigningKey {
    private const val PRIV_B64 =
        "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCyOu8b2+VkuXbe" +
        "DEb9g6LNNWp5gHecR9uBJOFc4roCReuS3GCqBvskFfd38Lxpp1+M6B+0XXKpn7A8" +
        "aD9n3+KK+jgmLmHDVOY3qqzeVY9GKSTXUiyLWyjLkyHpRnQhFuGcXIsD8IMMGGSh" +
        "6yVACb9Af6oWKqWiWe3KGlry+ArpyxCI9r5BC6umLkayvqGhXEJ8ge34A8Oa4NAR" +
        "0mYLeFx+0CeiQikRDbdtfP4Puf2XBGBhEpSHR75QVIvuVFNOBiwgPsxX3YrDN2u4" +
        "sxxWxFBEvOg35aktJDlqJ/OiYHUdXj/dyWBlKaRcABgPoDaqvcd7BbPbLfDrf4A3" +
        "fNBX1gYZAgMBAAECggEAA1px7FKNnSC9rIAV4lgZ5dXrp3amrstYeomteUxKlGIe" +
        "eb8DzRMlohL35YXDSmgZIhXYdIc+Zz6vR8sCKA50QlSNSPpIrIPc3dQsMuCFz3EU" +
        "+xL2A6xe3D9WjR9o7i9Hu6PEmaR/7LLKoD7EDsbtgPVzR2iSQPeY7nC4QG0btHTC" +
        "33Jf0MDbNzMARu6yN/wXaXDbJ+aNpxAT17W1eMd/Pxgd5i82BmHCTMpcbduxBa2Z" +
        "IT16iWaEWH2IdBANY9jtmA05v6Ibr+FWGD81rzj8ZNfhwDZZtq8hdmjMBKKgOX/d" +
        "EQXbYi2UeqxTc19V28i69zdtYHF40cj9IL7zIb2gEQKBgQC5Dud2o/XiHjCJ4YZ+" +
        "vf33G9YEtpXW7zl0xKsZxWNPjrj8WeFx43gf/rt96tGjH24fdbgRDxvUU2x/lj74" +
        "s8r7Rvuz8uRPEKWss2+s4mCO1gxdguqZtIKMEreYK90pUK3WFi7GqIiea5pNzBZT" +
        "s+oVwPLPckJIaKTbcvrHYGYRqQKBgQD2jfK/SWoe4n40joK8BRFOs5FBbkQJEpV1" +
        "8BHrQjjKNGqHTox/Gi60py995sDYNMLjRkjROsrYarV86bmvBPvjePCBXYU9HmDJ" +
        "17TKf/1Oo3ZPz4+BIljk8tRQVb13bMlZHbhcbkUaVjRwKQaA+GIGL5toIokJpfjy" +
        "oIWxlu/28QKBgQCan8hoyhC98WmvG2BMcCVOntSRNZo3b8U7OsSYEOSs6dzJBbSo" +
        "e164pRg12sl1GeLiqHK21j/zhg0HAhv1pAx7LlFLhyyan5c+mOM7uh7h2hmU3Ll2" +
        "2mul7FG49RWi2sWVNw24ccNNUy0nydnx8EcsC/8VtCuL4tu0fPrrMjG2mQKBgBWa" +
        "DkCwP/oAwin8qnuqvf91QC7JaHCbDjlNFWTVYoBk40iDm0+vjZQKaeDQDOlkhga/" +
        "q7WZPxiDEO+m0rwA5cjiWcAb34ahWL2WhqKPYDQ5oi4P83TO+5bjp7J6MKV8BJAo" +
        "SHTgvHE4SFPjZEx8dqowFZ+kFvmfbxZi9hO/M7shAoGAK5Qji5KUPc07AqL0bRN2" +
        "5CQadqOukKZSwpzOhRoM0RJgLnLHXE8qr9LAPiCDDIrrp2VBNC2QXcCNbmF+Gx/j" +
        "m9N6gTKQFUPOL+ZL/LiAyALFHhetrhyD7tHOpwKRtfQyaAOm6SG5Wd0E/Z1O/rOq" +
        "o4JyZoFNvGhtW/uuw53aS7M="

    private const val CERT_B64 =
        "MIIDFzCCAf+gAwIBAgIIWIgCW5QyIxowDQYJKoZIhvcNAQEMBQAwOTELMAkGA1UE" +
        "BhMCVVMxETAPBgNVBAoTCEFhYlRvQXBrMRcwFQYDVQQDEw5BYWJUb0FwayBEZWJ1" +
        "ZzAgFw0yNDAxMDIwMTA3MDdaGA8yMDczMTIyMDAxMDcwN1owOTELMAkGA1UEBhMC" +
        "VVMxETAPBgNVBAoTCEFhYlRvQXBrMRcwFQYDVQQDEw5BYWJUb0FwayBEZWJ1ZzCC" +
        "ASIwDQYJKoZIhvcNAQEBBQADggEPADCCAQoCggEBALI67xvb5WS5dt4MRv2Dos01" +
        "anmAd5xH24Ek4VziugJF65LcYKoG+yQV93fwvGmnX4zoH7RdcqmfsDxoP2ff4or6" +
        "OCYuYcNU5jeqrN5Vj0YpJNdSLItbKMuTIelGdCEW4ZxciwPwgwwYZKHrJUAJv0B/" +
        "qhYqpaJZ7coaWvL4CunLEIj2vkELq6YuRrK+oaFcQnyB7fgDw5rg0BHSZgt4XH7Q" +
        "J6JCKRENt218/g+5/ZcEYGESlIdHvlBUi+5UU04GLCA+zFfdisM3a7izHFbEUES8" +
        "6DflqS0kOWon86JgdR1eP93JYGUppFwAGA+gNqq9x3sFs9st8Ot/gDd80FfWBhkC" +
        "AwEAAaMhMB8wHQYDVR0OBBYEFNdcbt8IFIXH/azLOpgcdDsAXVDHMA0GCSqGSIb3" +
        "DQEBDAUAA4IBAQCj3ztRxBwyTE1EpWJYD2TSyNKS9tF9tLWU8B9PxbaduTwQTo+R" +
        "ZOreP1NBBioRfZ1jfkUc9/L2Ljx0cfcFpNZUK/12DgjxWgcl1jjQmlyJYB+jo+Mt" +
        "9rDERnsABq5DfCbvHMC/tq3ePKxMHXJ+Joy0b2qLnar2AzJStmg/mZh15QaYeuHk" +
        "bZ3UWKX/aZKfyZa4PvzvmBe7DTSsUKILkAI8dUgE2nXsAEQE4wYZY9pQoaONh8sm" +
        "gj2LJVZyvn/JqpW6DlvpOo39P7600QJemOIQLYECb5JyzbhGQ19hC18KVAxQxvBJ" +
        "nHibEutdDVR4b+QtYIF3V1qZaihXwO9JRxOz"

    private const val PUB_B64 =
        "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAsjrvG9vlZLl23gxG/YOi" +
        "zTVqeYB3nEfbgSThXOK6AkXrktxgqgb7JBX3d/C8aadfjOgftF1yqZ+wPGg/Z9/i" +
        "ivo4Ji5hw1TmN6qs3lWPRikk11Isi1soy5Mh6UZ0IRbhnFyLA/CDDBhkoeslQAm/" +
        "QH+qFiqlolntyhpa8vgK6csQiPa+QQurpi5Gsr6hoVxCfIHt+APDmuDQEdJmC3hc" +
        "ftAnokIpEQ23bXz+D7n9lwRgYRKUh0e+UFSL7lRTTgYsID7MV92KwzdruLMcVsRQ" +
        "RLzoN+WpLSQ5aifzomB1HV4/3clgZSmkXAAYD6A2qr3HewWz2y3w63+AN3zQV9YG" +
        "GQIDAQAB"

    fun create(): SigningKeyMaterial = SigningKeyMaterial(
        algorithm = KeyAlgorithm.RSA,
        privateKeyPkcs8 = Base64Decoder.decode(PRIV_B64),
        publicKeySpki = Base64Decoder.decode(PUB_B64),
        certificateChainX509 = listOf(Base64Decoder.decode(CERT_B64))
    )
}
