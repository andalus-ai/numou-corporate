package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/** Direct voting power aggregated across the register's explicitly weighted share classes. */
public record VotingControlPosition(
        PartyId shareholderPartyId,
        BigDecimal votingUnits,
        BigDecimal totalVotingUnits,
        BigDecimal votingPercentage
) implements Serializable {

    public VotingControlPosition {
        Objects.requireNonNull(shareholderPartyId, "shareholderPartyId cannot be null");
        Objects.requireNonNull(votingUnits, "votingUnits cannot be null");
        Objects.requireNonNull(totalVotingUnits, "totalVotingUnits cannot be null");
        Objects.requireNonNull(votingPercentage, "votingPercentage cannot be null");
        if (votingUnits.signum() < 0 || totalVotingUnits.signum() < 0
                || votingPercentage.signum() < 0 || votingPercentage.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("voting values must be non-negative and percentage cannot exceed 100");
        }
    }
}
