package org.oneticket.payments.store

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.oneticket.payments.domain.OutboxEvent
import org.springframework.data.domain.Persistable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "outbox_events")
class OutboxRow(
    @Id @Column(name = "id") var eventId: UUID,
    @Column(name = "event_type", nullable = false, length = 50) var eventType: String,
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false) var payload: String,
    @Column(name = "created_at", nullable = false) var createdAt: Instant,
    @Column(name = "published_at") var publishedAt: Instant? = null
) : Persistable<UUID> {
    // The id is assigned before insertion, as for payments: tell Spring Data the row is new.
    @Transient
    private var newRow: Boolean = true

    override fun getId(): UUID = eventId
    override fun isNew(): Boolean = newRow

    @PostLoad
    @PostPersist
    private fun markExisting() {
        newRow = false
    }

    override fun equals(other: Any?): Boolean = this === other || (other is OutboxRow && eventId == other.eventId)
    override fun hashCode(): Int = eventId.hashCode()

    fun toDomain() = OutboxEvent(eventId, eventType, payload, createdAt)
}

interface OutboxDataRepository : JpaRepository<OutboxRow, UUID> {
    @Query(
        value = "SELECT * FROM outbox_events WHERE published_at IS NULL " +
                "ORDER BY created_at LIMIT :limit FOR UPDATE SKIP LOCKED",
        nativeQuery = true
    )
    fun lockUnpublished(@Param("limit") limit: Int): List<OutboxRow>
}