package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Aggregated ownership attribution for one verified individual Party. */
public record BeneficialOwnerPosition(
        PartyId individualPartyId,
        BigDecimal attributableOwnershipPercentage,
        boolean ownershipThresholdMet,
        List<OwnershipPath> paths
) implements Serializable {

    public BeneficialOwnerPosition {
        Objects.requireNonNull(individualPartyId, "individualPartyId cannot be null");
        Objects.requireNonNull(attributableOwnershipPercentage, "attributableOwnershipPercentage cannot be null");
        paths = List.copyOf(Objects.requireNonNull(paths, "paths cannot be null"));
        if (paths.isEmpty()) throw new IllegalArgumentException("at least one ownership path is required");
        if (attributableOwnershipPercentage.signum() <= 0
                || attributableOwnershipPercentage.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("attributable ownership must be greater than 0 and at most 100");
        }
    }
}
