package tech.kayys.numou.company.domain.valueobject;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Immutable, traceable result of an ownership-threshold screen. */
public record BeneficialOwnershipAnalysisResult(
        LegalEntityId subjectLegalEntityId,
        Instant asOf,
        String jurisdictionCode,
        String policyCode,
        String policyVersion,
        BigDecimal ownershipThresholdPercentage,
        Completeness completeness,
        List<BeneficialOwnerPosition> beneficialOwnerCandidates,
        List<PartyId> unresolvedShareholderParties
) implements Serializable {

    public enum Completeness { COMPLETE, INCOMPLETE }

    public BeneficialOwnershipAnalysisResult {
        Objects.requireNonNull(subjectLegalEntityId, "subjectLegalEntityId cannot be null");
        Objects.requireNonNull(asOf, "asOf cannot be null");
        Objects.requireNonNull(jurisdictionCode, "jurisdictionCode cannot be null");
        Objects.requireNonNull(policyCode, "policyCode cannot be null");
        Objects.requireNonNull(policyVersion, "policyVersion cannot be null");
        Objects.requireNonNull(ownershipThresholdPercentage, "ownershipThresholdPercentage cannot be null");
        Objects.requireNonNull(completeness, "completeness cannot be null");
        beneficialOwnerCandidates = List.copyOf(Objects.requireNonNull(beneficialOwnerCandidates, "beneficialOwnerCandidates cannot be null"));
        unresolvedShareholderParties = List.copyOf(Objects.requireNonNull(
                unresolvedShareholderParties, "unresolvedShareholderParties cannot be null"));
        if (completeness == Completeness.COMPLETE && !unresolvedShareholderParties.isEmpty()) {
            throw new IllegalArgumentException("complete analysis cannot contain unresolved shareholders");
        }
    }
}
