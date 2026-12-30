package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.util.Objects;

/** Read-only current holding for one shareholder and one share class. */
public record OwnershipPosition(
        PartyId shareholderPartyId,
        ShareClassId shareClassId,
        ShareQuantity quantity
) implements Serializable {

    public OwnershipPosition {
        Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        Objects.requireNonNull(shareClassId, "shareClassId cannot be null");
        Objects.requireNonNull(quantity, "quantity cannot be null");
    }
}
