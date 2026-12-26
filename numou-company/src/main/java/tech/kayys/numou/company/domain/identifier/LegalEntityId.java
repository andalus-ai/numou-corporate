package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity of a corporate legal entity; distinct from PartyId and TenantId. */
public record LegalEntityId(UUID value) implements DomainId<UUID>, Serializable {

    public LegalEntityId {
        Objects.requireNonNull(value, "LegalEntityId value cannot be null");
    }

    public static LegalEntityId generate() {
        return new LegalEntityId(UUID.randomUUID());
    }

    public static LegalEntityId of(UUID value) {
        return new LegalEntityId(value);
    }

    public static LegalEntityId fromString(String value) {
        return new LegalEntityId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
