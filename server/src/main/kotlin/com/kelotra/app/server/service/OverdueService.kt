package com.kelotra.app.server.service

import com.kelotra.app.server.repository.BorrowingRepository
import java.time.LocalDate
import java.time.ZoneId

class OverdueService(
    private val borrowingRepository: BorrowingRepository,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
) {
    suspend fun refreshOverdue() {
        borrowingRepository.refreshOverdue(LocalDate.now(zoneId))
    }
}
