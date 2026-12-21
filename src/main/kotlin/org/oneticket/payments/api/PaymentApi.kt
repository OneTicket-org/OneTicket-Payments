package org.oneticket.payments.api

import org.oneticket.payments.dto.CreatePaymentRequest
import org.oneticket.payments.dto.PaymentResponse
import org.oneticket.payments.service.PaymentService

import org.springframework.http.CacheControl
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

import java.net.URI

@RestController
@RequestMapping("/api/v1/payments")
class PaymentsController(private val service: PaymentService) {

    @PostMapping
    fun createPayment(@RequestBody request: CreatePaymentRequest): ResponseEntity<PaymentResponse> {
        val validatedPayment = validate(request)
        val payment = service.createPayment(
            orderId = validatedPayment.orderId,
            customerId = validatedPayment.customerId,
            amount = validatedPayment.amount
        )

        return ResponseEntity.created(URI.create("/api/v1/payments/${payment.id}"))
            .eTag(etagOf(payment))
            .cacheControl(CacheControl.noStore())
            .body(PaymentResponse.fromPayment(payment))
    }

    @GetMapping("/{id}")
    fun getPayment(
        @PathVariable id: String,
        @RequestHeader(HttpHeaders.IF_NONE_MATCH, required = false) ifNoneMatch: String?
    ): ResponseEntity<PaymentResponse> {
        val payment = service.getPayment(requirePaymentId(id))
        val etag = etagOf(payment)
        if (matchesIfNoneMatch(ifNoneMatch, etag)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                .eTag(etag)
                .cacheControl(CacheControl.noStore())
                .build()
        }
        return ResponseEntity.ok()
            .eTag(etag)
            .cacheControl(CacheControl.noStore())
            .body(PaymentResponse.fromPayment(payment))
    }
}
