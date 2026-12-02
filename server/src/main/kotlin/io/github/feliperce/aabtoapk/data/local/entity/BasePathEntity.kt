package io.github.feliperce.aabtoapk.data.local.entity

import io.github.feliperce.aabtoapk.data.local.ExtractorDb
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass

class BasePathEntity(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<BasePathEntity>(ExtractorDb.BasePaths)

    var name by ExtractorDb.BasePaths.name
    var path by ExtractorDb.BasePaths.path
    var createdDate by ExtractorDb.BasePaths.createdDate
    var dateToRemove by ExtractorDb.BasePaths.dateToRemove
}
