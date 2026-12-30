package tech.kayys.numou.company.domain.service;

import tech.kayys.numou.company.domain.identifier.OrganizationUnitId;
import tech.kayys.numou.company.domain.valueobject.OrganizationUnitReference;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure domain policy for validating a proposed parent relationship.
 *
 * <p>The application layer loads the candidate parent's ancestry in a
 * consistent transaction and supplies it from immediate parent to root.
 * This policy performs no repository or network access.
 */
public final class OrganizationHierarchy {

    private OrganizationHierarchy() {
    }

    public static void validateParentChange(
            OrganizationUnitId currentUnitId,
            PartyId organizationPartyId,
            OrganizationUnitReference newParent,
            List<OrganizationUnitReference> parentToRootPath) {

        Objects.requireNonNull(currentUnitId, "currentUnitId cannot be null");
        Objects.requireNonNull(organizationPartyId, "organizationPartyId cannot be null");
        Objects.requireNonNull(parentToRootPath, "parentToRootPath cannot be null");

        if (newParent == null) {
            if (!parentToRootPath.isEmpty()) {
                throw new IllegalArgumentException("A root unit cannot have an ancestor path");
            }
            return;
        }

        if (parentToRootPath.isEmpty() || !newParent.equals(parentToRootPath.get(0))) {
            throw new IllegalArgumentException("Ancestor path must start with the proposed parent");
        }

        Set<OrganizationUnitId> visited = new HashSet<>();
        for (int index = 0; index < parentToRootPath.size(); index++) {
            OrganizationUnitReference ancestor = Objects.requireNonNull(
                    parentToRootPath.get(index), "ancestor path cannot contain null");
            if (!visited.add(ancestor.id())) {
                throw new IllegalArgumentException("Ancestor path contains a cycle");
            }
            if (currentUnitId.equals(ancestor.id())) {
                throw new IllegalArgumentException("Reparenting would create a hierarchy cycle");
            }
            if (!organizationPartyId.equals(ancestor.organizationPartyId())) {
                throw new IllegalArgumentException("Parent hierarchy must belong to the same organization Party");
            }
            if (index + 1 < parentToRootPath.size()) {
                OrganizationUnitId expectedParent = parentToRootPath.get(index + 1).id();
                if (!expectedParent.equals(ancestor.parentUnitId())) {
                    throw new IllegalArgumentException("Ancestor path does not follow the persisted parent links");
                }
            } else if (ancestor.parentUnitId() != null) {
                throw new IllegalArgumentException("Ancestor path must terminate at a root unit");
            }
        }
    }
}
