package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity for a legal entity's share class. */
public record ShareClassId(UUID value) implements DomainId<UUID>, Serializable {

    public ShareClassId {
        Objects.requireNonNull(value, "ShareClassId value cannot be null");
    }

    public static ShareClassId generate() { return new ShareClassId(UUID.randomUUID()); }
    public static ShareClassId of(UUID value) { return new ShareClassId(value); }
    public static ShareClassId fromString(String value) { return new ShareClassId(UUID.fromString(value)); }

    @Override public String toString() { return value.toString(); }
}
