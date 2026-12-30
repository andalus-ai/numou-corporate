package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity of an effective-dated legal-entity relationship. */
public record LegalEntityRelationshipId(UUID value) implements DomainId<UUID>, Serializable {
    public LegalEntityRelationshipId {
        Objects.requireNonNull(value, "LegalEntityRelationshipId value cannot be null");
    }
    public static LegalEntityRelationshipId generate() {
        return new LegalEntityRelationshipId(UUID.randomUUID());
    }
    public static LegalEntityRelationshipId of(UUID value) {
        return new LegalEntityRelationshipId(value);
    }
    @Override public String toString() { return value.toString(); }
}
