# Numou Corporate architecture

## Mission

Provide reusable corporate-domain capabilities for representing legal entities and the structures and governance relationships around them. The repository is not a general ERP container and must not absorb capabilities merely because companies use them.

## Core concepts

### Legal entity and company

A legal entity is the legally recognized organization registered under a jurisdiction and legal form. A company profile is a business-facing representation associated with a legal entity. A future design may support non-company legal entities and unincorporated organizations; avoid encoding all organizations as one narrow company type.

Do not equate:
- legal entity with tenant;
- legal entity with Party/person identity;
- company profile with tenant/product settings;
- branch with legal subsidiary;
- corporate office with a security role;
- shareholder with employee.

Use the canonical `Party` and `PartyId` from `numou-ecosystem-domain` as the cross-domain identity. A `LegalEntity` is a corporate legal-registration aggregate associated with an organization Party; it is not a second Party registry. `LegalEntityId` identifies the corporate legal record and is deliberately distinct from both `PartyId` and `TenantId`. The application boundary must verify that the referenced Party exists and has `PartyKind.ORGANIZATION`; the aggregate must not duplicate that identity lookup. `OrganizationUnitId` identifies a structural node, while `OrganizationUnitType` distinguishes headquarters, branch, division, and department. A subsidiary is represented by a distinct `LegalEntity` with its own Party/legal registration, not by a branch node.

#### Implemented legal-entity baseline (M1)

`numou-company` now contains an additive `LegalEntity` aggregate, `LegalEntityId`, `LegalEntityStatus`, `RegistrationIdentifier`, and the `corporate.legal-entity.registered` domain event. The aggregate owns legal name, jurisdiction, legal-form code, registration identifier, and lifecycle transitions (draft, registered, suspended, reinstated, dissolved). Registration identifiers are scoped to the entity jurisdiction. The aggregate does not own Party creation, tenant settings, branding, currency defaults, security settings, employee counts, or document bytes.

`CompanyProfile` is the focused business-facing profile aggregate. It references canonical `PartyId` and may reference a `LegalEntityId`; the application boundary validates both references. It owns display name, website, and industry/business type. Party/contact/address data remains in the canonical ecosystem identity/contact contracts; this aggregate must not duplicate email, phone, or postal addresses. It does not own tenant routing/domains, product configuration, branding assets, employee counts, security settings, or legal registration.

The former `Company` aggregate and `CompanyRepository` are now deprecated, not removed. The repository inventory found no in-repository consumers, persistence adapters, or mappings; external consumers and deployed schemas remain unknown. Keep the legacy API until those are inventoried and migrated. Do not automatically map `CompanySettings`: its fields span Tenancy, product configuration, Branding, and Security and require separate destination contracts.

The company domain module depends on `numou-ecosystem-domain` solely to reference the canonical `PartyId`; ecosystem domain itself depends on Foundation, so this does not introduce a dependency cycle.

## Organization structure

Model corporate structure independently from workforce assignments. `OrganizationUnit` is the canonical hierarchy node, associated with the organization's canonical PartyId and optionally a LegalEntityId. Its type distinguishes headquarters, branch, division, and department. Parent links are one-way references; do not persist duplicate child lists. `OrganizationHierarchy` validates a proposed parent against a parent-to-root ancestry snapshot, rejecting self-links, cycles, malformed paths, and cross-Party hierarchies. The application layer must load that ancestry consistently and perform the reparent operation transactionally with concurrency protection; the pure domain policy cannot prevent a stale-snapshot race on its own.

A subsidiary is a separate `LegalEntity`, not an `OrganizationUnitType`. A unit's optional LegalEntityId associates an operating unit with the legal entity under which it operates. The parent-subsidiary legal relationship itself is deferred to the ownership/governance model in M3; this M2 hierarchy does not claim to model it. Workforce owns employee assignments, manager relationships, cost-centre allocation where tied to employment/finance processes, and job roles. The legacy `Department` aggregate is deprecated and retained for migration compatibility; do not extend it for new functionality.

### Ownership and governance

The first ownership slice is an `OwnershipRegister` aggregate scoped to one `LegalEntityId`. It owns immutable share-class definitions, current direct shareholder positions, and an append-only history of issue, transfer, and cancellation changes. Each shareholder is referenced by canonical `PartyId`; the application boundary verifies that the legal entity and shareholder Parties exist and are eligible under the applicable jurisdiction. The aggregate does not create Party records.

`ShareQuantity` uses `BigDecimal` with a bounded precision (18 digits, at most 8 fractional digits); binary floating-point is prohibited. A share class declares its authorized quantity and issuance cannot exceed that ceiling. Transfers and cancellations cannot exceed the current holder's position. Changes are applied in non-decreasing effective-time order and retain both effective and recorded timestamps. This initial model deliberately rejects retroactive changes rather than silently rewriting the current cap table; corrections need an explicit, auditable correction workflow.

Direct ownership analysis is a pure domain service over the append-only change history. It reconstructs positions at an explicit effective timestamp, calculates ownership percentage only within each share class, and calculates voting control using each class's explicit `VotingWeight` (votes per share). Legacy share-class construction defaults to one vote per share for source compatibility; non-voting classes use zero. No aggregate ownership percentage is produced across unlike share classes, and non-voting shares do not inflate the voting denominator. Percentages use decimal arithmetic at a documented scale and rounding mode.

Direct ownership and voting analysis do not, by themselves, determine beneficial owners or indirect ownership. Do not infer beneficial ownership from direct share percentages alone. Finance owns valuation and accounting; `numou-syirkah` owns partnership agreements, partner economics, and capital-contribution lifecycles.

#### Effective-dated legal-entity relationships (M3.2b foundation)

`LegalEntityRelationship` records a typed relationship between two distinct `LegalEntityId` values. The initial supported relationship is `PARENT_SUBSIDIARY`; it is separate from `OrganizationUnit` hierarchy and from direct shareholding. Relationships have a half-open effective interval [effectiveFrom, effectiveUntil) and a recorded timestamp, allowing historical structure queries without overwriting earlier assertions.

`LegalEntityRelationshipGraph` validates the effective graph at an explicit instant, rejects self-parenting, duplicate active edges, and cycles, and returns all reachable legal parents nearest-first. Multiple legal parents are preserved; the generic corporate core does not silently impose a single-parent rule. Application/persistence adapters must load a consistent relationship snapshot and serialize concurrent relationship changes to prevent write-skew cycles.

This is a relationship-graph foundation, not a legal conclusion engine. It does not equate a parent-subsidiary assertion with a percentage of shares, voting rights, or beneficial ownership. Indirect ownership and beneficial-owner determinations require explicit shareholder-to-legal-entity identity mapping, complete effective-dated share/voting data, and jurisdiction-configurable rules with traceable evidence. No default beneficial-ownership threshold is embedded in the domain. Legal and regulatory interpretations remain policy inputs; missing or ambiguous data must produce an indeterminate result rather than an invented owner.


#### Indirect ownership and beneficial-owner screening (M3.2c foundation)

`DirectOwnershipInterest` is the normalized, effective-dated economic ownership edge consumed by the look-through service. The application adapter must derive it from authoritative register evidence and applicable share-class/jurisdiction rules. It must not add percentages across unlike share classes or treat votes-per-share as economic ownership. The input is scoped to one legal entity and one shareholder Party and carries effective and recorded timestamps.

`BeneficialOwnershipAnalysisService` traverses ownership edges from a target legal entity through explicitly supplied canonical Party-to-`LegalEntityId` associations. Only Parties independently verified as natural persons by the ecosystem/application boundary are terminal beneficial-owner candidates. An unmapped Party is reported as unresolved and makes the result `INCOMPLETE`; it is never silently assumed to be a person or ignored. Corporate ownership cycles, duplicate active edges, and normalized direct totals above 100 percent are rejected.

Each path is retained with its legal-entity chain, shareholder Party chain, and multiplicative attributable ownership percentage. Distinct paths to the same verified individual are aggregated, with totals above 100 percent rejected. The result records jurisdiction, policy code/version, threshold, as-of instant, completeness, candidate positions, and unresolved Parties. `BeneficialOwnershipPolicy` requires an explicit jurisdiction, version, effective interval, and ownership threshold; the domain supplies no universal threshold.

This is an explainable ownership-threshold screen, not a complete legal determination of beneficial ownership. It does not calculate indirect voting control, contractual control, nominee/trust arrangements, control by other means, or legal exceptions. It does not infer an ownership percentage from parent-subsidiary relationships. Those determinations require further jurisdiction-specific policy and evidence. A complete result means the supplied ownership graph was fully traversed under this model, not that every legal form of control has been assessed. Finance remains responsible for valuation/accounting; `numou-syirkah` remains responsible for partnership agreements and partner economics.

Governance remains a separate capability: offices, director/officer appointments, mandates, committees, resolutions, meeting decisions, and evidence references. Governance office holders reference PartyId; employment and job positions remain Workforce concerns, and permissions remain Security concerns.

### Compliance

Corporate compliance models obligations applicable to a legal entity or corporate structure, assessment state, due dates, evidence references, exceptions, and remediation. Regulatory catalogs and jurisdiction-specific interpretation should be pluggable. File bytes belong to Numou Document; approval execution belongs to workflow; access decisions belong to Security.

## Layering

Target dependency direction:

```text
API / adapters
     |
Application use cases and ports
     |
Corporate domain model
     |
Numou Foundation contracts
```

- Domain: identifiers, value objects, aggregates, invariants, domain events.
- Application: commands, queries, handlers, transaction/UoW ports, policy interfaces.
- Adapters: persistence, messaging, REST/gRPC, external registries.
- BOM: dependency alignment only; no runtime business logic.

Do not add infrastructure dependencies to domain modules. Cross-repository integrations should use published public contracts, not sibling-repository source paths or internal implementation packages.

## Tenant and actor context

Tenant context is supplied by the application/platform boundary and enforced by the persistence/application adapter. Domain objects may carry tenant ownership only when it is a real invariant of that concept. Do not make every domain aggregate tenant-aware by default.

Actor identity should reference canonical identity/party contracts. Authorization is delegated to Security. Audit records should be emitted through the shared audit contract; domain events describe business facts and are not a substitute for a security-grade audit trail.

## Domain event guidance

Publish business facts such as legal-entity registered, legal name changed, organization unit established, organization unit reparented, ownership changed, director appointed, resolution adopted, and compliance assessment completed. Events should have stable names, schema versions, occurrence time, aggregate identity, and correlation/causation metadata supplied by shared messaging contracts. Do not publish sensitive document contents or unnecessary personal data.

## Migration principles

The current model is an early baseline. Refactor additively:
1. establish ownership and contract tests;
2. introduce new focused concepts and migration paths;
3. deprecate mixed-responsibility fields and methods;
4. migrate consumers;
5. remove legacy APIs only in a documented breaking release.

No data migration or compatibility break should be made without an explicit consumer inventory.
