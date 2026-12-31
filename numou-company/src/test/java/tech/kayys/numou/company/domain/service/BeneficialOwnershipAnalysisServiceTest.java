package tech.kayys.numou.company.domain.service;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.BeneficialOwnershipAnalysisResult;
import tech.kayys.numou.company.domain.valueobject.BeneficialOwnershipPolicy;
import tech.kayys.numou.company.domain.valueobject.DirectOwnershipInterest;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BeneficialOwnershipAnalysisServiceTest {

    private static final Instant JANUARY = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant FEBRUARY = Instant.parse("2026-02-01T00:00:00Z");
    private static final Instant MARCH = Instant.parse("2026-03-01T00:00:00Z");

    private final BeneficialOwnershipAnalysisService service = new BeneficialOwnershipAnalysisService();

    @Test
    void calculatesIndirectOwnershipAcrossMultipleLegalEntities() {
        LegalEntityId target = LegalEntityId.generate();
        LegalEntityId holding = LegalEntityId.generate();
        PartyId holdingParty = PartyId.generate();
        PartyId individual = PartyId.generate();

        BeneficialOwnershipAnalysisResult result = analyze(target, FEBRUARY,
                List.of(interest(target, holdingParty, "60", JANUARY, null),
                        interest(holding, individual, "50", JANUARY, null)),
                Map.of(holdingParty, holding), Set.of(individual), "25");

        assertThat(result.completeness()).isEqualTo(BeneficialOwnershipAnalysisResult.Completeness.COMPLETE);
        assertThat(result.beneficialOwnerCandidates()).singleElement().satisfies(owner -> {
            assertThat(owner.individualPartyId()).isEqualTo(individual);
            assertThat(owner.attributableOwnershipPercentage()).isEqualByComparingTo("30.00000000");
            assertThat(owner.ownershipThresholdMet()).isTrue();
            assertThat(owner.paths()).singleElement().satisfies(path -> {
                assertThat(path.legalEntityChain()).containsExactly(target, holding);
                assertThat(path.shareholderChain()).containsExactly(holdingParty, individual);
            });
        });
    }

    @Test
    void aggregatesDistinctDirectAndIndirectPathsForSameVerifiedIndividual() {
        LegalEntityId target = LegalEntityId.generate();
        LegalEntityId holding = LegalEntityId.generate();
        PartyId holdingParty = PartyId.generate();
        PartyId individual = PartyId.generate();

        BeneficialOwnershipAnalysisResult result = analyze(target, FEBRUARY,
                List.of(interest(target, individual, "20", JANUARY, null),
                        interest(target, holdingParty, "60", JANUARY, null),
                        interest(holding, individual, "50", JANUARY, null)),
                Map.of(holdingParty, holding), Set.of(individual), "50");

        assertThat(result.beneficialOwners()).singleElement().satisfies(owner -> {
            assertThat(owner.attributableOwnershipPercentage()).isEqualByComparingTo("50.00000000");
            assertThat(owner.ownershipThresholdMet()).isTrue();
            assertThat(owner.paths()).hasSize(2);
        });
    }

    @Test
    void unknownUnmappedShareholderMakesResultIncompleteInsteadOfAssumingPerson() {
        LegalEntityId target = LegalEntityId.generate();
        PartyId unknown = PartyId.generate();

        BeneficialOwnershipAnalysisResult result = analyze(target, FEBRUARY,
                List.of(interest(target, unknown, "100", JANUARY, null)),
                Map.of(), Set.of(), "25");

        assertThat(result.completeness()).isEqualTo(BeneficialOwnershipAnalysisResult.Completeness.INCOMPLETE);
        assertThat(result.beneficialOwners()).isEmpty();
        assertThat(result.unresolvedShareholderParties()).containsExactly(unknown);
    }

    @Test
    void ignoresInterestsOutsideTheirEffectiveInterval() {
        LegalEntityId target = LegalEntityId.generate();
        PartyId individual = PartyId.generate();

        BeneficialOwnershipAnalysisResult result = analyze(target, MARCH,
                List.of(interest(target, individual, "100", JANUARY, FEBRUARY)),
                Map.of(), Set.of(individual), "25");

        assertThat(result.completeness()).isEqualTo(BeneficialOwnershipAnalysisResult.Completeness.COMPLETE);
        assertThat(result.beneficialOwners()).isEmpty();
    }

    @Test
    void rejectsCircularCorporateOwnershipPaths() {
        LegalEntityId first = LegalEntityId.generate();
        LegalEntityId second = LegalEntityId.generate();
        PartyId firstParty = PartyId.generate();
        PartyId secondParty = PartyId.generate();

        assertThatThrownBy(() -> analyze(first, FEBRUARY,
                List.of(interest(first, secondParty, "60", JANUARY, null),
                        interest(second, firstParty, "50", JANUARY, null)),
                Map.of(firstParty, first, secondParty, second), Set.of(), "25"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("circular corporate ownership");
    }

    @Test
    void requiresAnExplicitEffectiveJurisdictionPolicy() {
        LegalEntityId target = LegalEntityId.generate();
        PartyId individual = PartyId.generate();
        BeneficialOwnershipPolicy expired = policy("25", JANUARY, FEBRUARY);

        assertThatThrownBy(() -> service.analyze(target, MARCH, expired,
                List.of(interest(target, individual, "100", JANUARY, null)),
                Map.of(), Set.of(individual)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("policy is not effective");
    }

    @Test
    void rejectsInconsistentDirectOwnershipTotals() {
        LegalEntityId target = LegalEntityId.generate();
        PartyId first = PartyId.generate();
        PartyId second = PartyId.generate();

        assertThatThrownBy(() -> analyze(target, FEBRUARY,
                List.of(interest(target, first, "70", JANUARY, null),
                        interest(target, second, "40", JANUARY, null)),
                Map.of(), Set.of(first, second), "25"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceed 100 percent");
    }

    private BeneficialOwnershipAnalysisResult analyze(
            LegalEntityId target,
            Instant asOf,
            List<DirectOwnershipInterest> interests,
            Map<PartyId, LegalEntityId> entities,
            Set<PartyId> individuals,
            String threshold) {
        return service.analyze(target, asOf, policy(threshold, JANUARY, null),
                interests, entities, individuals);
    }

    private static BeneficialOwnershipPolicy policy(String threshold, Instant from, Instant until) {
        return new BeneficialOwnershipPolicy("ID", "ID-BO-OWNERSHIP", "1.0",
                new BigDecimal(threshold), from, until);
    }

    private static DirectOwnershipInterest interest(
            LegalEntityId owned, PartyId shareholder, String percentage, Instant from, Instant until) {
        return new DirectOwnershipInterest(owned, shareholder, new BigDecimal(percentage), from, until, from);
    }
}
