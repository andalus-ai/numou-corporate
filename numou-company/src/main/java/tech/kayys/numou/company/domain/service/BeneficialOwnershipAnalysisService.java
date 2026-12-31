package tech.kayys.numou.company.domain.service;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.BeneficialOwnerPosition;
import tech.kayys.numou.company.domain.valueobject.BeneficialOwnershipAnalysisResult;
import tech.kayys.numou.company.domain.valueobject.BeneficialOwnershipPolicy;
import tech.kayys.numou.company.domain.valueobject.DirectOwnershipInterest;
import tech.kayys.numou.company.domain.valueobject.OwnershipPath;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure look-through ownership attribution and explicit-threshold screening.
 *
 * <p>The caller supplies a consistent, effective-dated ownership snapshot,
 * canonical Party-to-LegalEntity associations, and Parties independently
 * verified as natural persons. Unknown Parties remain unresolved; they are
 * never silently treated as individuals or discarded.
 *
 * <p>Each direct interest must already be normalized to one legally meaningful
 * economic ownership percentage by the application adapter. This service
 * multiplies percentages along each ownership path and aggregates distinct
 * paths for the same individual. It does not calculate voting control,
 * contractual control, or jurisdictional legal conclusions beyond the
 * explicit ownership threshold supplied.
 */
public final class BeneficialOwnershipAnalysisService {

    private static final int SCALE = 8;
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public BeneficialOwnershipAnalysisResult analyze(
            LegalEntityId subjectLegalEntityId,
            Instant asOf,
            BeneficialOwnershipPolicy policy,
            List<DirectOwnershipInterest> ownershipInterests,
            Map<PartyId, LegalEntityId> legalEntityByParty,
            Set<PartyId> verifiedIndividualParties) {
        LegalEntityId subject = Objects.requireNonNull(subjectLegalEntityId, "subjectLegalEntityId cannot be null");
        Instant instant = Objects.requireNonNull(asOf, "asOf cannot be null");
        BeneficialOwnershipPolicy rule = Objects.requireNonNull(policy, "policy cannot be null");
        Objects.requireNonNull(ownershipInterests, "ownershipInterests cannot be null");
        Objects.requireNonNull(legalEntityByParty, "legalEntityByParty cannot be null");
        Objects.requireNonNull(verifiedIndividualParties, "verifiedIndividualParties cannot be null");

        if (!rule.isEffectiveAt(instant)) {
            throw new IllegalArgumentException("beneficial-ownership policy is not effective at the requested timestamp");
        }

        Map<PartyId, LegalEntityId> entityByParty = Map.copyOf(legalEntityByParty);
        Set<PartyId> individuals = Set.copyOf(verifiedIndividualParties);
        if (entityByParty.keySet().stream().anyMatch(individuals::contains)) {
            throw new IllegalArgumentException("a Party cannot be both a legal-entity Party and a verified individual");
        }
        if (new HashSet<>(entityByParty.values()).size() != entityByParty.size()) {
            throw new IllegalArgumentException("each LegalEntityId must map to exactly one canonical PartyId");
        }

        Map<LegalEntityId, List<DirectOwnershipInterest>> byOwnedEntity = new HashMap<>();
        Set<String> activeEdges = new HashSet<>();
        for (DirectOwnershipInterest interest : ownershipInterests) {
            DirectOwnershipInterest candidate = Objects.requireNonNull(interest, "ownership interest cannot be null");
            if (!candidate.isEffectiveAt(instant)) continue;
            String edgeKey = candidate.ownedLegalEntityId() + ":" + candidate.shareholderPartyId();
            if (!activeEdges.add(edgeKey)) {
                throw new IllegalArgumentException("duplicate active direct ownership interest: " + edgeKey);
            }
            byOwnedEntity.computeIfAbsent(candidate.ownedLegalEntityId(), ignored -> new ArrayList<>())
                    .add(candidate);
        }
        byOwnedEntity.values().forEach(edges -> edges.sort(
                Comparator.comparing(edge -> edge.shareholderPartyId().toString())));
        validateDirectTotals(byOwnedEntity);

        Traversal traversal = new Traversal(entityByParty, individuals, byOwnedEntity);
        traversal.walk(subject, instant, BigDecimal.ONE,
                new ArrayList<>(List.of(subject)), new ArrayList<>(), new HashSet<>());

        List<BeneficialOwnerPosition> owners = traversal.pathsByIndividual.entrySet().stream()
                .map(entry -> {
                    BigDecimal total = entry.getValue().stream()
                            .map(OwnershipPath::attributableOwnershipPercentage)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    if (total.compareTo(HUNDRED) > 0) {
                        throw new IllegalArgumentException(
                                "aggregated ownership paths exceed 100 percent for individual Party "
                                        + entry.getKey());
                    }
                    return new BeneficialOwnerPosition(entry.getKey(), total,
                            total.compareTo(rule.ownershipThresholdPercentage()) >= 0, entry.getValue());
                })
                .sorted(Comparator.comparing(position -> position.individualPartyId().toString()))
                .toList();

        List<PartyId> unresolved = traversal.unresolved.stream()
                .sorted(Comparator.comparing(PartyId::toString))
                .toList();
        return new BeneficialOwnershipAnalysisResult(subject, instant, rule.jurisdictionCode(),
                rule.policyCode(), rule.policyVersion(), rule.ownershipThresholdPercentage(),
                unresolved.isEmpty() ? BeneficialOwnershipAnalysisResult.Completeness.COMPLETE
                        : BeneficialOwnershipAnalysisResult.Completeness.INCOMPLETE,
                owners, unresolved);
    }

    private void validateDirectTotals(Map<LegalEntityId, List<DirectOwnershipInterest>> byOwnedEntity) {
        for (Map.Entry<LegalEntityId, List<DirectOwnershipInterest>> entry : byOwnedEntity.entrySet()) {
            BigDecimal total = entry.getValue().stream()
                    .map(DirectOwnershipInterest::ownershipPercentage)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(HUNDRED) > 0) {
                throw new IllegalArgumentException(
                        "normalized direct ownership interests exceed 100 percent for " + entry.getKey());
            }
        }
    }

    private static final class Traversal {
        private final Map<PartyId, LegalEntityId> entityByParty;
        private final Set<PartyId> individuals;
        private final Map<LegalEntityId, List<DirectOwnershipInterest>> byOwnedEntity;
        private final Map<PartyId, List<OwnershipPath>> pathsByIndividual = new LinkedHashMap<>();
        private final Set<PartyId> unresolved = new HashSet<>();

        private Traversal(
                Map<PartyId, LegalEntityId> entityByParty,
                Set<PartyId> individuals,
                Map<LegalEntityId, List<DirectOwnershipInterest>> byOwnedEntity) {
            this.entityByParty = entityByParty;
            this.individuals = individuals;
            this.byOwnedEntity = byOwnedEntity;
        }

        private void walk(
                LegalEntityId currentEntity,
                Instant asOf,
                BigDecimal cumulativeFraction,
                List<LegalEntityId> entityChain,
                List<PartyId> shareholderChain,
                Set<LegalEntityId> pathEntities) {
            if (!pathEntities.add(currentEntity)) {
                throw new IllegalArgumentException("circular corporate ownership path detected");
            }
            for (DirectOwnershipInterest interest : byOwnedEntity.getOrDefault(currentEntity, List.of())) {
                BigDecimal nextFraction = cumulativeFraction
                        .multiply(interest.ownershipPercentage())
                        .divide(HUNDRED, 16, java.math.RoundingMode.HALF_UP);
                List<PartyId> nextShareholders = new ArrayList<>(shareholderChain);
                nextShareholders.add(interest.shareholderPartyId());

                if (individuals.contains(interest.shareholderPartyId())) {
                    BigDecimal percentage = nextFraction.multiply(HUNDRED)
                            .setScale(SCALE, java.math.RoundingMode.HALF_UP);
                    OwnershipPath path = new OwnershipPath(interest.shareholderPartyId(),
                            entityChain, nextShareholders, percentage);
                    pathsByIndividual.computeIfAbsent(interest.shareholderPartyId(), ignored -> new ArrayList<>())
                            .add(path);
                    continue;
                }

                LegalEntityId parentEntity = entityByParty.get(interest.shareholderPartyId());
                if (parentEntity == null) {
                    unresolved.add(interest.shareholderPartyId());
                    continue;
                }
                if (pathEntities.contains(parentEntity)) {
                    throw new IllegalArgumentException("circular corporate ownership path detected");
                }
                List<LegalEntityId> nextEntities = new ArrayList<>(entityChain);
                nextEntities.add(parentEntity);
                walk(parentEntity, asOf, nextFraction, nextEntities, nextShareholders,
                        new HashSet<>(pathEntities));
            }
        }
    }
}
