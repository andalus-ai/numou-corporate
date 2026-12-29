package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.util.Objects;
import java.io.Serializable;
import java.util.UUID;

/** @deprecated Branches are {@code OrganizationUnitType.BRANCH} nodes identified by OrganizationUnitId. */
@Deprecated(since = "0.2.0", forRemoval = false)
public record BranchId(UUID value) implements DomainId<UUID>, Serializable {

    public BranchId {
        Objects.requireNonNull(value, "BranchId value cannot be null");
    }

    public static BranchId of(UUID value) {
        return new BranchId(value);
    }

    public static BranchId generate() {
        return new BranchId(UUID.randomUUID());
    }

    public static BranchId fromString(String value) {
        return new BranchId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return "BranchId{" + value + "}";
    }
}
