package org.oneticket.payments.api

import org.oneticket.payments.domain.Payment

/** Strong ETag carrying the row version ([API-29], contract example `"v2"`). */
fun etagOf(payment: Payment): String = "\"v${payment.version}\""

/** `If-None-Match` matching: `*` or any listed entity tag, weak prefix ignored ([API-32]). */
fun matchesIfNoneMatch(header: String?, etag: String): Boolean {
    if (header == null) return false
    return header.split(",")
        .map { it.trim().removePrefix("W/") }
        .any { it == "*" || it == etag }
}

