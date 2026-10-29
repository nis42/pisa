package com.pisa.app.feature.greeting.data.mapper

import com.pisa.app.core.sync.SyncStatus
import com.pisa.app.feature.greeting.data.local.GreetingEntity
import com.pisa.app.feature.greeting.data.remote.GreetingDto
import com.pisa.app.feature.greeting.domain.model.Greeting

fun GreetingEntity.toDomain(): Greeting =
    Greeting(message = message, isSynced = syncStatus == SyncStatus.SYNCED)

fun GreetingEntity.toDto(): GreetingDto = GreetingDto(message = message)

fun GreetingDto.toEntity(syncStatus: SyncStatus): GreetingEntity =
    GreetingEntity(message = message, syncStatus = syncStatus)
