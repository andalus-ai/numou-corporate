package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity for the ownership register of one legal entity. */
public record OwnershipRegisterId(UUID value) implements DomainId<UUID>, Serializable {

    public OwnershipRegisterId {
        Objects.requireNonNull(value, "OwnershipRegisterId value cannot be null");
    }

    public static OwnershipRegisterId generate() { return new OwnershipRegisterId(UUID.randomUUID()); }
    public static OwnershipRegisterId of(UUID value) { return new OwnershipRegisterId(value); }
    public static OwnershipRegisterId fromString(String value) { return new OwnershipRegisterId(UUID.fromString(value)); }

    @Override public String toString() { return value.toString(); }
}
