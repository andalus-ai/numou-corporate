package tech.kayys.numou.company.domain.identifier;

import tech.kayys.numou.foundation.domain.identifier.DomainId;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/** Stable identity of a business-facing corporate profile. */
public record CompanyProfileId(UUID value) implements DomainId<UUID>, Serializable {

    public CompanyProfileId {
        Objects.requireNonNull(value, "CompanyProfileId value cannot be null");
    }

    public static CompanyProfileId generate() {
        return new CompanyProfileId(UUID.randomUUID());
    }

    public static CompanyProfileId of(UUID value) {
        return new CompanyProfileId(value);
    }

    public static CompanyProfileId fromString(String value) {
        return new CompanyProfileId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
