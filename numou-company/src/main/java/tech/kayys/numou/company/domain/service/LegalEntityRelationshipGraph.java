package tech.kayys.numou.company.domain.service;

import tech.kayys.numou.company.domain.identifier.LegalEntityId;
import tech.kayys.numou.company.domain.valueobject.LegalEntityRelationship;
import tech.kayys.numou.company.domain.identifier.LegalEntityRelationshipId;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure, effective-date-aware policy for legal-entity relationship graphs.
 *
 * <p>Relationships point from parent to subsidiary. The policy rejects cycles
 * at the requested effective instant and exposes all reachable legal parents.
 * It deliberately does not infer share ownership, voting control, or beneficial
 * ownership from a parent-subsidiary assertion.
 */
public final class LegalEntityRelationshipGraph {

    public void validateAt(Instant asOf, List<LegalEntityRelationship> relationships) {
        Objects.requireNonNull(asOf, "asOf cannot be null");
        Objects.requireNonNull(relationships, "relationships cannot be null");

        Map<LegalEntityId, List<LegalEntityId>> childrenByParent = new HashMap<>();
        Set<String> activeEdges = new HashSet<>();
        Set<LegalEntityRelationshipId> relationshipIds = new HashSet<>();
        for (LegalEntityRelationship relationship : relationships) {
            LegalEntityRelationship candidate = Objects.requireNonNull(
                    relationship, "relationship cannot be null");
            if (!relationshipIds.add(candidate.id())) {
                throw new IllegalArgumentException("duplicate legal-entity relationship id");
            }
            if (!candidate.isEffectiveAt(asOf)) continue;

            String edge = candidate.parentLegalEntityId() + "->" + candidate.subsidiaryLegalEntityId();
            if (!activeEdges.add(edge)) {
                throw new IllegalArgumentException("duplicate active legal-entity relationship: " + edge);
            }
            childrenByParent.computeIfAbsent(candidate.parentLegalEntityId(), ignored -> new ArrayList<>())
                    .add(candidate.subsidiaryLegalEntityId());
        }

        Set<LegalEntityId> complete = new HashSet<>();
        Set<LegalEntityId> visiting = new HashSet<>();
        Set<LegalEntityId> nodes = new HashSet<>(childrenByParent.keySet());
        childrenByParent.values().forEach(nodes::addAll);
        for (LegalEntityId node : nodes) {
            detectCycle(node, childrenByParent, visiting, complete);
        }
    }

    /**
     * Returns every legal parent reachable from the supplied entity, nearest
     * first. Multiple legal parents are retained rather than silently choosing
     * one; the application layer remains responsible for loading a consistent
     * snapshot and enforcing jurisdiction-specific rules.
     */
    public List<LegalEntityId> ancestorsOf(
            LegalEntityId legalEntityId,
            Instant asOf,
            List<LegalEntityRelationship> relationships) {
        LegalEntityId subject = Objects.requireNonNull(legalEntityId, "legalEntityId cannot be null");
        validateAt(asOf, relationships);

        Map<LegalEntityId, List<LegalEntityId>> parentsByChild = new HashMap<>();
        for (LegalEntityRelationship relationship : relationships) {
            if (relationship.isEffectiveAt(asOf)) {
                parentsByChild.computeIfAbsent(relationship.subsidiaryLegalEntityId(), ignored -> new ArrayList<>())
                        .add(relationship.parentLegalEntityId());
            }
        }
        parentsByChild.values().forEach(parents ->
                parents.sort(Comparator.comparing(LegalEntityId::toString)));

        List<LegalEntityId> ancestors = new ArrayList<>();
        Set<LegalEntityId> visited = new HashSet<>();
        ArrayDeque<LegalEntityId> queue = new ArrayDeque<>(
                parentsByChild.getOrDefault(subject, List.of()));
        while (!queue.isEmpty()) {
            LegalEntityId parent = queue.removeFirst();
            if (visited.add(parent)) {
                ancestors.add(parent);
                queue.addAll(parentsByChild.getOrDefault(parent, List.of()));
            }
        }
        return List.copyOf(ancestors);
    }

    private void detectCycle(
            LegalEntityId node,
            Map<LegalEntityId, List<LegalEntityId>> childrenByParent,
            Set<LegalEntityId> visiting,
            Set<LegalEntityId> complete) {
        if (complete.contains(node)) return;
        if (!visiting.add(node)) {
            throw new IllegalArgumentException("legal-entity relationship graph contains a cycle");
        }
        for (LegalEntityId child : childrenByParent.getOrDefault(node, List.of())) {
            detectCycle(child, childrenByParent, visiting, complete);
        }
        visiting.remove(node);
        complete.add(node);
    }
}
