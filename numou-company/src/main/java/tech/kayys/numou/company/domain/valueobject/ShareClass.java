package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.ShareClassId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;

/** Immutable legal share-class definition, authorized quantity, and voting weight. */
public record ShareClass(
        ShareClassId id,
        String code,
        String name,
        ShareQuantity authorizedShares,
        VotingWeight votingWeight
) implements Serializable {

    public ShareClass {
        Objects.requireNonNull(id, "id cannot be null");
        code = normalizeCode(code);
        name = requireText(name, "name");
        Objects.requireNonNull(authorizedShares, "authorizedShares cannot be null");
        Objects.requireNonNull(votingWeight, "votingWeight cannot be null");
    }

    /** Compatibility constructor: existing classes retain one vote per share. */
    public ShareClass(ShareClassId id, String code, String name, ShareQuantity authorizedShares) {
        this(id, code, name, authorizedShares, VotingWeight.of(BigDecimal.ONE));
    }

    private static String normalizeCode(String value) {
        String normalized = requireText(value, "code").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9._-]{0,31}")) {
            throw new IllegalArgumentException("share class code contains unsupported characters");
        }
        return normalized;
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " cannot be null");
        String normalized = value.trim();
        if (normalized.isEmpty()) throw new IllegalArgumentException(field + " cannot be blank");
        return normalized;
    }
}
