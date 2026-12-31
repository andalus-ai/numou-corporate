package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Jurisdiction-normalized direct economic ownership interest in one legal entity.
 *
 * <p>The application adapter must derive this percentage from authoritative,
 * effective-dated instruments and applicable share-class rules. It must not
 * sum unlike share-class percentages or infer economic value from voting weight.
 */
public record DirectOwnershipInterest(
        LegalEntityId ownedLegalEntityId,
        PartyId shareholderPartyId,
        BigDecimal ownershipPercentage,
        Instant effectiveFrom,
        Instant effectiveUntil,
        Instant recordedAt
) implements Serializable {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public DirectOwnershipInterest {
        Objects.requireNonNull(ownedLegalEntityId, "ownedLegalEntityId cannot be null");
        Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        Objects.requireNonNull(ownershipPercentage, "ownershipPercentage cannot be null");
        Objects.requireNonNull(effectiveFrom, "effectiveFrom cannot be null");
        Objects.requireNonNull(recordedAt, "recordedAt cannot be null");
        BigDecimal normalized = ownershipPercentage.stripTrailingZeros();
        if (normalized.scale() < 0) normalized = normalized.setScale(0);
        if (normalized.signum() <= 0 || normalized.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("ownershipPercentage must be greater than 0 and at most 100");
        }
        if (normalized.scale() > 8 || normalized.precision() > 18) {
            throw new IllegalArgumentException("ownershipPercentage supports at most 18 digits and 8 decimal places");
        }
        ownershipPercentage = normalized;
        if (effectiveUntil != null && !effectiveUntil.isAfter(effectiveFrom)) {
            throw new IllegalArgumentException("effectiveUntil must be after effectiveFrom");
        }
    }

    public boolean isEffectiveAt(Instant instant) {
        Objects.requireNonNull(instant, "instant cannot be null");
        return !instant.isBefore(effectiveFrom)
                && (effectiveUntil == null || instant.isBefore(effectiveUntil));
    }
}
