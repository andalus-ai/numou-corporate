package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Explainable look-through path from the analyzed entity to a verified
 * individual Party. Legal entities are ordered target-first, then upstream.
 */
public record OwnershipPath(
        PartyId individualPartyId,
        List<LegalEntityId> legalEntityChain,
        List<PartyId> shareholderChain,
        BigDecimal attributableOwnershipPercentage
) implements Serializable {

    public OwnershipPath {
        Objects.requireNonNull(individualPartyId, "individualPartyId cannot be null");
        legalEntityChain = List.copyOf(Objects.requireNonNull(legalEntityChain, "legalEntityChain cannot be null"));
        shareholderChain = List.copyOf(Objects.requireNonNull(shareholderChain, "shareholderChain cannot be null"));
        Objects.requireNonNull(attributableOwnershipPercentage, "attributableOwnershipPercentage cannot be null");
        if (legalEntityChain.isEmpty() || shareholderChain.isEmpty()
                || shareholderChain.get(shareholderChain.size() - 1) != individualPartyId
                && !shareholderChain.get(shareholderChain.size() - 1).equals(individualPartyId)) {
            throw new IllegalArgumentException("ownership path must terminate at its individual Party");
        }
        if (attributableOwnershipPercentage.signum() <= 0
                || attributableOwnershipPercentage.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("path ownership percentage must be greater than 0 and at most 100");
        }
    }
}
