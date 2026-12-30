package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.LegalEntityRelationshipId;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

/**
 * Immutable legal relationship between two distinct legal entities.
 *
 * <p>The effective interval is half-open: effectiveFrom is inclusive and
 * effectiveUntil is exclusive. A null effectiveUntil means no known end.
 * recordedAt is the time this assertion entered the corporate record.
 */
public record LegalEntityRelationship(
        LegalEntityRelationshipId id,
        LegalEntityId parentLegalEntityId,
        LegalEntityId subsidiaryLegalEntityId,
        LegalEntityRelationshipType type,
        Instant effectiveFrom,
        Instant effectiveUntil,
        Instant recordedAt
) implements Serializable {

    public LegalEntityRelationship {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(parentLegalEntityId, "parentLegalEntityId cannot be null");
        Objects.requireNonNull(subsidiaryLegalEntityId, "subsidiaryLegalEntityId cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom cannot be null");
        Objects.requireNonNull(recordedAt, "recordedAt cannot be null");
        if (parentLegalEntityId.equals(subsidiaryLegalEntityId)) {
            throw new IllegalArgumentException("a legal entity cannot be its own parent");
        }
        if (effectiveUntil != null && !effectiveUntil.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveUntil must be after effectiveFrom");
        }
    }

    public static LegalEntityRelationship parentSubsidiary(
            LegalEntityRelationshipId id,
            LegalEntityId parent,
            LegalEntityId subsidiary,
            Instant effectiveFrom,
            Instant effectiveUntil,
            Instant recordedAt) {
        return new LegalEntityRelationship(id, parent, subsidiary,
                LegalEntityRelationshipType.PARENT_SUBSIDIARY,
                effectiveFrom, effectiveUntil, recordedAt);
    }

    public boolean isEffectiveAt(Instant instant) {
        Objects.requireNonNull(instant, "instant cannot be null");
        return !instant.isBefore(effectiveFrom)
                && (effectiveUntil == null || instant.isBefore(effectiveUntil));
    }
}
