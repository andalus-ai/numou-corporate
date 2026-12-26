package tech.kayys.numou.company.domain.event;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.foundation.domain.event.DomainEvent;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Business fact emitted when a legal entity completes its registration lifecycle. */
public record LegalEntityRegistered(
        UUID eventId,
        Instant occurredAt,
        UUID legalEntityId,
        UUID partyId,
        String jurisdictionCode,
        String legalFormCode
) implements DomainEvent {

    public LegalEntityRegistered {
        Objects.requireNonNull(eventId, "eventId cannot be null");
        Objects.requireNonNull(occurredAt, "occurredAt cannot be null");
        Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        Objects.requireNonNull(partyId, "partyId cannot be null");
        Objects.requireNonNull(jurisdictionCode, "jurisdictionCode cannot be null");
        Objects.requireNonNull(legalFormCode, "legalFormCode cannot be null");
    }

    public static LegalEntityRegistered of(
            LegalEntityId legalEntityId,
            UUID partyId,
            String jurisdictionCode,
            String legalFormCode) {
        return new LegalEntityRegistered(
                UUID.randomUUID(), Instant.now(), legalEntityId.value(),
                partyId, jurisdictionCode, legalFormCode);
    }

    @Override
    public String eventType() {
        return "corporate.legal-entity.registered";
    }
}
