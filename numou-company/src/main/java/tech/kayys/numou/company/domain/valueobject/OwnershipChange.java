package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Immutable, append-only business record of an issued-share register change. */
public record OwnershipChange(
        UUID changeId,
        OwnershipChangeType type,
        ShareClassId shareClassId,
        PartyId fromPartyId,
        PartyId toPartyId,
        ShareQuantity quantity,
        Instant effectiveAt,
        Instant recordedAt
) implements Serializable {

    public OwnershipChange {
        Objects.requireNonNull(changeId, "changeId cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(shareClassId, "shareClassId cannot be null");
        Objects.requireNonNull(quantity, "quantity cannot be null");
        Objects.requireNonNull(effectiveAt, "effectiveAt cannot be null");
        Objects.requireNonNull(recordedAt, "recordedAt cannot be null");
        switch (type) {
            case ISSUE -> {
                if (fromPartyId != null || toPartyId == null) {
                    throw new IllegalArgumentException("issue requires only a receiving shareholder");
                }
            }
            case TRANSFER -> {
                if (fromPartyId == null || toPartyId == null || fromPartyId.equals(toPartyId)) {
                    throw new IllegalArgumentException("transfer requires two different shareholders");
                }
            }
            case CANCEL -> {
                if (fromPartyId == null || toPartyId != null) {
                    throw new IllegalArgumentException("cancellation requires only a delivering shareholder");
                }
            }
        }
    }

    public static OwnershipChange create(
            OwnershipChangeType type, ShareClassId shareClassId,
            PartyId fromPartyId, PartyId toPartyId, ShareQuantity quantity, Instant effectiveAt) {
        return new OwnershipChange(UUID.randomUUID(), type, shareClassId, fromPartyId,
                toPartyId, quantity, effectiveAt, Instant.now());
    }
}
