package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity for a corporate organizational unit. */
public record OrganizationUnitId(UUID value) implements DomainId<UUID>, Serializable {

    public OrganizationUnitId {
        Objects.requireNonNull(value, "OrganizationUnitId value cannot be null");
    }

    public static OrganizationUnitId generate() {
        return new OrganizationUnitId(UUID.randomUUID());
    }

    public static OrganizationUnitId of(UUID value) {
        return new OrganizationUnitId(value);
    }

    public static OrganizationUnitId fromString(String value) {
        return new OrganizationUnitId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
