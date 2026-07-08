package com.kelotra.app.data.remote.repository

import com.kelotra.app.data.remote.dto.BorrowingResponseDto
import com.kelotra.app.data.remote.dto.BorrowingRequestDto
import com.kelotra.app.data.remote.dto.PagedResponseDto
import com.kelotra.app.data.remote.dto.RejectBorrowingRequestDto
import com.kelotra.app.data.remote.dto.ReturnRequestDto
import com.kelotra.app.data.remote.dto.VerifyReturnRequestDto
import com.kelotra.app.data.remote.network.ApiResult
import com.kelotra.app.data.remote.source.ApiBorrowingDataSource
import com.kelotra.app.data.remote.source.RemoteBorrowingQuery
import com.kelotra.app.domain.model.BorrowingRequestFormData
import com.kelotra.app.domain.model.ReturnRequestFormData
import com.kelotra.app.domain.model.ReturnVerificationFormData

class ApiBorrowingRepository(
    private val dataSource: ApiBorrowingDataSource,
) {
    suspend fun getMyBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        dataSource.getMyBorrowings(query)

    suspend fun getAdminBorrowings(
        query: RemoteBorrowingQuery = RemoteBorrowingQuery(),
    ): ApiResult<PagedResponseDto<BorrowingResponseDto>> =
        dataSource.getAdminBorrowings(query)

    suspend fun getBorrowingDetail(id: String): ApiResult<BorrowingResponseDto> =
        dataSource.getBorrowingDetail(id)

    suspend fun createBorrowing(form: BorrowingRequestFormData): ApiResult<BorrowingResponseDto> =
        dataSource.createBorrowing(
            BorrowingRequestDto(
                assetId = form.assetId,
                borrowerContact = form.borrowerContact.trim(),
                eventName = form.eventName.trim(),
                quantity = form.quantity,
                borrowDate = form.borrowDate.trim(),
                dueDate = form.dueDate.trim(),
                notes = form.notes.trim(),
            ),
        )

    suspend fun approveBorrowing(id: String): ApiResult<BorrowingResponseDto> =
        dataSource.approveBorrowing(id)

    suspend fun rejectBorrowing(
        id: String,
        reason: String,
    ): ApiResult<BorrowingResponseDto> =
        dataSource.rejectBorrowing(
            id = id,
            request = RejectBorrowingRequestDto(reason = reason.trim()),
        )

    suspend fun createReturnRequest(
        borrowingId: String,
        form: ReturnRequestFormData,
    ): ApiResult<BorrowingResponseDto> =
        dataSource.createReturnRequest(
            id = borrowingId,
            request = ReturnRequestDto(
                returnDate = form.returnDate.trim(),
                returnedQuantity = form.returnedQuantity,
                returnCondition = form.returnCondition.name,
                notes = form.notes.trim(),
            ),
        )

    suspend fun verifyReturn(
        borrowingId: String,
        form: ReturnVerificationFormData,
    ): ApiResult<BorrowingResponseDto> =
        dataSource.verifyReturn(
            id = borrowingId,
            request = VerifyReturnRequestDto(
                acceptedQuantity = form.acceptedQuantity,
                finalCondition = form.returnCondition.name,
                notes = form.notes.trim(),
            ),
        )
}
