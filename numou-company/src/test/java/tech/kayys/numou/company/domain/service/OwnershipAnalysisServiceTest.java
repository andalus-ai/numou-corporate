package tech.kayys.numou.company.domain.service;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.ShareClassId;
import tech.kayys.numou.company.domain.valueobject.OwnershipAnalysisResult;
import tech.kayys.numou.company.domain.valueobject.OwnershipChange;
import tech.kayys.numou.company.domain.valueobject.OwnershipChangeType;
import tech.kayys.numou.company.domain.valueobject.ShareClass;
import tech.kayys.numou.company.domain.valueobject.ShareQuantity;
import tech.kayys.numou.company.domain.valueobject.VotingWeight;
import tech.kayys.numou.ecosystem.domain.party.PartyId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OwnershipAnalysisServiceTest {

    private static final Instant JANUARY = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant FEBRUARY = Instant.parse("2026-02-01T00:00:00Z");
    private static final Instant MARCH = Instant.parse("2026-03-01T00:00:00Z");

    private final OwnershipAnalysisService service = new OwnershipAnalysisService();

    @Test
    void calculatesOwnershipPercentagesWithinEachShareClassOnly() {
        ShareClassId ordinaryId = ShareClassId.generate();
        ShareClassId preferenceId = ShareClassId.generate();
        PartyId alice = PartyId.generate();
        PartyId bob = PartyId.generate();
        List<ShareClass> classes = List.of(
                shareClass(ordinaryId, "ORD", "1000", "1"),
                shareClass(preferenceId, "PREF", "1000", "0"));
        List<OwnershipChange> changes = List.of(
                issue(ordinaryId, alice, "600", JANUARY),
                issue(ordinaryId, bob, "400", JANUARY),
                issue(preferenceId, alice, "100", JANUARY),
                issue(preferenceId, bob, "300", JANUARY));

        OwnershipAnalysisResult result = service.analyze(FEBRUARY, changes, classes);

        assertThat(result.shareClassOwnership()).hasSize(4);
        assertThat(result.shareClassOwnership())
                .filteredOn(row -> row.shareholderPartyId().equals(alice) && row.shareClassId().equals(ordinaryId))
                .singleElement().satisfies(row -> {
                    assertThat(row.ownershipPercentage()).isEqualByComparingTo("60.00000000");
                    assertThat(row.issuedQuantity().value()).isEqualByComparingTo("1000");
                });
        assertThat(result.shareClassOwnership())
                .filteredOn(row -> row.shareholderPartyId().equals(bob) && row.shareClassId().equals(preferenceId))
                .singleElement().satisfies(row ->
                    assertThat(row.ownershipPercentage()).isEqualByComparingTo("75.00000000"));
    }

    @Test
    void calculatesVotingControlUsingPerClassVotingWeights() {
        ShareClassId ordinaryId = ShareClassId.generate();
        ShareClassId superVotingId = ShareClassId.generate();
        PartyId alice = PartyId.generate();
        PartyId bob = PartyId.generate();
        List<ShareClass> classes = List.of(
                shareClass(ordinaryId, "ORD", "1000", "1"),
                shareClass(superVotingId, "SUPER", "100", "10"));
        List<OwnershipChange> changes = List.of(
                issue(ordinaryId, alice, "60", JANUARY),
                issue(ordinaryId, bob, "40", JANUARY),
                issue(superVotingId, alice, "10", JANUARY));

        OwnershipAnalysisResult result = service.analyze(FEBRUARY, changes, classes);

        assertThat(result.totalVotingUnits()).isEqualByComparingTo("200");
        assertThat(result.votingControl())
                .filteredOn(row -> row.shareholderPartyId().equals(alice))
                .singleElement().satisfies(row -> {
                    assertThat(row.votingUnits()).isEqualByComparingTo("160");
                    assertThat(row.votingPercentage()).isEqualByComparingTo("80.00000000");
                });
        assertThat(result.votingControl())
                .filteredOn(row -> row.shareholderPartyId().equals(bob))
                .singleElement().satisfies(row ->
                    assertThat(row.votingPercentage()).isEqualByComparingTo("20.00000000"));
    }

    @Test
    void reconstructsOwnershipAtAnEffectiveDateAndExcludesLaterTransfer() {
        ShareClassId ordinaryId = ShareClassId.generate();
        PartyId alice = PartyId.generate();
        PartyId bob = PartyId.generate();
        List<ShareClass> classes = List.of(shareClass(ordinaryId, "ORD", "100", "1"));
        List<OwnershipChange> changes = List.of(
                issue(ordinaryId, alice, "100", JANUARY),
                transfer(ordinaryId, alice, bob, "40", MARCH));

        OwnershipAnalysisResult beforeTransfer = service.analyze(FEBRUARY, changes, classes);
        OwnershipAnalysisResult afterTransfer = service.analyze(Instant.parse("2026-04-01T00:00:00Z"), changes, classes);

        assertThat(beforeTransfer.shareClassOwnership()).singleElement()
                .satisfies(row -> {
                    assertThat(row.shareholderPartyId()).isEqualTo(alice);
                    assertThat(row.ownershipPercentage()).isEqualByComparingTo("100");
                });
        assertThat(afterTransfer.shareClassOwnership()).hasSize(2);
        assertThat(afterTransfer.shareClassOwnership())
                .filteredOn(row -> row.shareholderPartyId().equals(alice))
                .singleElement().satisfies(row -> assertThat(row.ownershipPercentage()).isEqualByComparingTo("60"));
        assertThat(afterTransfer.shareClassOwnership())
                .filteredOn(row -> row.shareholderPartyId().equals(bob))
                .singleElement().satisfies(row -> assertThat(row.ownershipPercentage()).isEqualByComparingTo("40"));
    }

    @Test
    void nonVotingSharesDoNotInflateVotingDenominator() {
        ShareClassId votingId = ShareClassId.generate();
        ShareClassId nonVotingId = ShareClassId.generate();
        PartyId alice = PartyId.generate();
        PartyId bob = PartyId.generate();
        List<ShareClass> classes = List.of(
                shareClass(votingId, "VOTE", "100", "1"),
                shareClass(nonVotingId, "NONVOTE", "100", "0"));
        List<OwnershipChange> changes = List.of(
                issue(votingId, alice, "50", JANUARY),
                issue(votingId, bob, "50", JANUARY),
                issue(nonVotingId, alice, "100", JANUARY));

        OwnershipAnalysisResult result = service.analyze(FEBRUARY, changes, classes);

        assertThat(result.totalVotingUnits()).isEqualByComparingTo("100");
        assertThat(result.votingControl()).allSatisfy(row ->
                assertThat(row.votingPercentage()).isEqualByComparingTo("50.00000000"));
    }

    @Test
    void rejectsHistoryThatExceedsAuthorizedSharesOrReferencesUnknownClass() {
        ShareClassId classId = ShareClassId.generate();
        PartyId alice = PartyId.generate();
        ShareClass ordinary = shareClass(classId, "ORD", "10", "1");

        assertThatThrownBy(() -> service.analyze(FEBRUARY,
                List.of(issue(classId, alice, "11", JANUARY)), List.of(ordinary)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("authorized");
        assertThatThrownBy(() -> service.analyze(FEBRUARY,
                List.of(issue(ShareClassId.generate(), alice, "1", JANUARY)), List.of(ordinary)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown share class");
    }

    @Test
    void usesOneVotePerShareForLegacyShareClassConstructor() {
        ShareClass legacy = new ShareClass(
                ShareClassId.generate(), "LEGACY", "Legacy class", ShareQuantity.of("100"));

        assertThat(legacy.votingWeight().votesPerShare()).isEqualByComparingTo(BigDecimal.ONE);
    }

    private static ShareClass shareClass(ShareClassId id, String code, String authorized, String votes) {
        return new ShareClass(id, code, code, ShareQuantity.of(authorized), VotingWeight.of(votes));
    }

    private static OwnershipChange issue(ShareClassId id, PartyId holder, String quantity, Instant at) {
        return OwnershipChange.create(OwnershipChangeType.ISSUE, id, null, holder, ShareQuantity.of(quantity), at);
    }

    private static OwnershipChange transfer(
            ShareClassId id, PartyId from, PartyId to, String quantity, Instant at) {
        return OwnershipChange.create(OwnershipChangeType.TRANSFER, id, from, to, ShareQuantity.of(quantity), at);
    }
}
