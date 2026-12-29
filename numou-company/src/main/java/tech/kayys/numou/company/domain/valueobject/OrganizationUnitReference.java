package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.OrganizationUnitId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.util.Objects;

/**
 * Immutable hierarchy snapshot supplied by the application boundary.
 * It deliberately carries no mutable aggregate or persistence reference.
 */
public record OrganizationUnitReference(
        OrganizationUnitId id,
        OrganizationUnitId parentUnitId,
        PartyId organizationPartyId) {

    public OrganizationUnitReference {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(organizationPartyId, "organizationPartyId cannot be null");
    }
}
