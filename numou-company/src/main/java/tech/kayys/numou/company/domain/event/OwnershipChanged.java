package tech.kayys.numou.company.domain.event;

import tech.kayys.numou.company.domain.identifier.OwnershipRegisterId;
import tech.kayys.numou.company.domain.valueobject.OwnershipChange;
import tech.kayys.numou.foundation.domain.event.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Domain event for an issued-share change; contains identifiers, not personal data. */
public record OwnershipChanged(
        UUID eventId,
        Instant occurredAt,
        UUID ownershipRegisterId,
        UUID legalEntityId,
        OwnershipChange change
) implements DomainEvent {

    public OwnershipChanged {
        Objects.requireNonNull(eventId, "eventId cannot be null");
        Objects.requireNonNull(occurredAt, "occurredAt cannot be null");
        Objects.requireNonNull(ownershipRegisterId, "ownershipRegisterId cannot be null");
        Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        Objects.requireNonNull(change, "change cannot be null");
    }

    public static OwnershipChanged of(
            OwnershipRegisterId registerId, UUID legalEntityId, OwnershipChange change) {
        return new OwnershipChanged(UUID.randomUUID(), Instant.now(),
                registerId.value(), legalEntityId, change);
    }

    @Override public String eventType() { return "corporate.ownership.changed"; }
}
