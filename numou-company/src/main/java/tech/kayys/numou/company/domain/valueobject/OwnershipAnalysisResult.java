package tech.kayys.numou.company.domain.valueobject;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Immutable direct ownership and voting analysis as of an effective timestamp. */
public record OwnershipAnalysisResult(
        Instant asOf,
        List<ShareClassOwnership> shareClassOwnership,
        List<VotingControlPosition> votingControl,
        BigDecimal totalVotingUnits
) implements Serializable {

    public OwnershipAnalysisResult {
        Objects.requireNonNull(asOf, "asOf cannot be null");
        shareClassOwnership = List.copyOf(Objects.requireNonNull(shareClassOwnership, "shareClassOwnership cannot be null"));
        votingControl = List.copyOf(Objects.requireNonNull(votingControl, "votingControl cannot be null"));
        Objects.requireNonNull(totalVotingUnits, "totalVotingUnits cannot be null");
        if (totalVotingUnits.signum() < 0) throw new IllegalArgumentException("totalVotingUnits cannot be negative");
    }
}
