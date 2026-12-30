package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/** Direct shareholding and percentage within one explicitly identified share class. */
public record ShareClassOwnership(
        PartyId shareholderPartyId,
        ShareClassId shareClassId,
        ShareQuantity quantity,
        ShareQuantity issuedQuantity,
        BigDecimal ownershipPercentage
) implements Serializable {

    public ShareClassOwnership {
        Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        Objects.requireNonNull(shareClassId, "shareClassId cannot be null");
        Objects.requireNonNull(quantity, "quantity cannot be null");
        Objects.requireNonNull(issuedQuantity, "issuedQuantity cannot be null");
        Objects.requireNonNull(ownershipPercentage, "ownershipPercentage cannot be null");
        if (ownershipPercentage.signum() < 0 || ownershipPercentage.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("ownership percentage must be between 0 and 100");
        }
    }
}
