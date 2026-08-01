package feature.extractor.mapper

import data.local.entity.KeystoreEntity
import feature.extractor.model.Keystore

fun KeystoreEntity.toKeystore() =
    Keystore(
        id = id,
        name = name,
        path = path,
        password = password,
        keyAlias = keyAlias,
        keyPassword = keyPassword
    )

fun List<KeystoreEntity>.toKeystoreList() =
    map {
        it.toKeystore()
    }

fun Keystore.toKeystoreEntity() =
    KeystoreEntity(
        id = id,
        name = name,
        path = path,
        password = password,
        keyAlias = keyAlias,
        keyPassword = keyPassword
    )

fun List<Keystore>.toKeystoreEntityList() =
    map {
        it.toKeystoreEntity()
    }
