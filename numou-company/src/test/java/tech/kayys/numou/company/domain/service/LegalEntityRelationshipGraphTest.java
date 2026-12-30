package tech.kayys.numou.company.domain.service;

import org.junit.jupiter.api.Test;
import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.identifier.LegalEntityRelationshipId;
import tech.kayys.numou.company.domain.valueobject.LegalEntityRelationship;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LegalEntityRelationshipGraphTest {

    private static final Instant JANUARY = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant FEBRUARY = Instant.parse("2026-02-01T00:00:00Z");
    private static final Instant MARCH = Instant.parse("2026-03-01T00:00:00Z");

    private final LegalEntityRelationshipGraph graph = new LegalEntityRelationshipGraph();

    @Test
    void resolvesAllEffectiveParentsNearestFirst() {
        LegalEntityId ultimate = LegalEntityId.generate();
        LegalEntityId intermediate = LegalEntityId.generate();
        LegalEntityId subsidiary = LegalEntityId.generate();
        List<LegalEntityRelationship> relationships = List.of(
                relationship(ultimate, intermediate, JANUARY, null),
                relationship(intermediate, subsidiary, JANUARY, null));

        assertThat(graph.ancestorsOf(subsidiary, FEBRUARY, relationships))
                .containsExactly(intermediate, ultimate);
    }

    @Test
    void rejectsCyclesInEffectiveGraph() {
        LegalEntityId first = LegalEntityId.generate();
        LegalEntityId second = LegalEntityId.generate();
        List<LegalEntityRelationship> relationships = List.of(
                relationship(first, second, JANUARY, null),
                relationship(second, first, JANUARY, null));

        assertThatThrownBy(() -> graph.validateAt(FEBRUARY, relationships))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cycle");
    }

    @Test
    void evaluatesRelationshipsAtTheirEffectiveInterval() {
        LegalEntityId parent = LegalEntityId.generate();
        LegalEntityId subsidiary = LegalEntityId.generate();
        List<LegalEntityRelationship> relationships = List.of(
                relationship(parent, subsidiary, JANUARY, MARCH));

        assertThat(graph.ancestorsOf(subsidiary, FEBRUARY, relationships)).containsExactly(parent);
        assertThat(graph.ancestorsOf(subsidiary, MARCH, relationships)).isEmpty();
    }

    @Test
    void rejectsSelfParentAndDuplicateActiveEdge() {
        LegalEntityId entity = LegalEntityId.generate();
        assertThatThrownBy(() -> relationship(entity, entity, JANUARY, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("own parent");

        LegalEntityId parent = LegalEntityId.generate();
        LegalEntityId child = LegalEntityId.generate();
        List<LegalEntityRelationship> duplicates = List.of(
                relationship(parent, child, JANUARY, null),
                relationship(parent, child, FEBRUARY, null));
        assertThatThrownBy(() -> graph.validateAt(MARCH, duplicates))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicate active");
    }

    @Test
    void rejectsDuplicateRelationshipIdentifiers() {
        LegalEntityRelationshipId duplicateId = LegalEntityRelationshipId.generate();
        LegalEntityId firstParent = LegalEntityId.generate();
        LegalEntityId secondParent = LegalEntityId.generate();
        LegalEntityId child = LegalEntityId.generate();
        List<LegalEntityRelationship> relationships = List.of(
                LegalEntityRelationship.parentSubsidiary(
                        duplicateId, firstParent, child, JANUARY, null, JANUARY),
                LegalEntityRelationship.parentSubsidiary(
                        duplicateId, secondParent, child, JANUARY, null, JANUARY));

        assertThatThrownBy(() -> graph.validateAt(FEBRUARY, relationships))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicate legal-entity relationship id");
    }

    @Test
    void supportsMultipleParentsWithoutInventingSingleParentSemantics() {
        LegalEntityId firstParent = LegalEntityId.generate();
        LegalEntityId secondParent = LegalEntityId.generate();
        LegalEntityId subsidiary = LegalEntityId.generate();
        List<LegalEntityRelationship> relationships = List.of(
                relationship(firstParent, subsidiary, JANUARY, null),
                relationship(secondParent, subsidiary, JANUARY, null));

        assertThat(graph.ancestorsOf(subsidiary, FEBRUARY, relationships))
                .containsExactlyInAnyOrder(firstParent, secondParent);
    }

    private static LegalEntityRelationship relationship(
            LegalEntityId parent, LegalEntityId child, Instant from, Instant until) {
        return LegalEntityRelationship.parentSubsidiary(
                LegalEntityRelationshipId.generate(), parent, child, from, until, from);
    }
}
