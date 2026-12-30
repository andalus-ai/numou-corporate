package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.util.Objects;
import java.io.Serializable;
import java.util.UUID;

/** @deprecated Use {@link OrganizationUnitId} for new corporate structure. */
@Deprecated(since = "0.2.0", forRemoval = false)
public record DepartmentId(UUID value) implements DomainId<UUID>, Serializable {

    public DepartmentId {
        Objects.requireNonNull(value, "DepartmentId value cannot be null");
    }

    public static DepartmentId of(UUID value) {
        return new DepartmentId(value);
    }

    public static DepartmentId generate() {
        return new DepartmentId(UUID.randomUUID());
    }

    public static DepartmentId fromString(String value) {
        return new DepartmentId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return "DepartmentId{" + value + "}";
    }
}
