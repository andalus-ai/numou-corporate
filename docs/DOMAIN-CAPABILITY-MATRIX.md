# Corporate domain capability matrix

Status: initial ownership baseline, 2026-12-26.

This matrix defines what belongs in `numou-corporate` and what must be reused from other Numou repositories. It is an ownership guide, not a mandate to create every listed module immediately.

| Capability | Owner | Corporate responsibility | Boundary / integration |
|---|---|---|---|
| Party/person/organization identity | Numou Ecosystem (`numou-ecosystem-domain`) | Reference a party as a shareholder, director, officer, representative, or contact | Reuse canonical Party/PartyId; application boundary verifies PartyKind; no parallel identity registry |
| Legal entity | Corporate | Legal registration, legal name, jurisdiction, legal form, lifecycle, registration identifiers | A legal entity is not a tenant or login principal |
| Company profile | Corporate | Corporate-facing profile and legal entity association | Keep tenant configuration and product settings elsewhere |
| Organization structure | Corporate | `OrganizationUnit` hierarchy; headquarters, branches, divisions, departments; legal-entity association | Subsidiaries are separate `LegalEntity` records; Workforce references units but owns employee assignments |
| Departments | Corporate / Workforce boundary | Structural departments are `OrganizationUnitType.DEPARTMENT` nodes | Workforce owns employee assignment, managers, and HR lifecycle |
| Positions and job roles | Workforce | Employment positions, job catalog, employee assignments | Corporate may reference accountable offices/titles for governance |
| Ownership | Corporate | Direct legal share classes, authorized quantities, direct shareholder positions, effective-dated ownership percentages per class, and weighted voting control | Use PartyId; do not infer cross-class ownership or beneficial ownership; valuation/accounting belongs to Finance |\n| Legal entity relationships | Corporate | Effective-dated parent-subsidiary assertions and acyclic legal-entity relationship graph | Separate from OrganizationUnit hierarchy and direct shareholding; does not itself establish beneficial ownership or voting control |\n| Beneficial ownership | Corporate | Explainable look-through of normalized direct economic ownership edges, explicit Party-to-LegalEntity associations, verified individual endpoints, jurisdiction/version-specific ownership threshold screening | Incomplete when any shareholder Party is unresolved; no default threshold; no indirect voting/contractual control or legal exceptions inferred |
| Governance | Corporate | Directors, officers, committees, mandates, resolutions, meeting decisions | Identity references office holders; authorization remains Security |
| Corporate compliance | Corporate | Corporate obligations, applicability, assessments, evidence references, remediation tracking | Regulatory content may be jurisdiction-specific; do not claim to be a universal compliance engine |
| Audit trail | Shared Numou audit/platform capability | Emit auditable corporate domain events and references | Reuse shared audit infrastructure; immutable audit evidence is not a mutable aggregate log |
| Authentication / authorization | Security | No ownership | Never own users, credentials, roles, permissions, or access decisions |
| Tenant lifecycle/context | Tenancy | No ownership | TenantId is context supplied by platform/application boundary |
| Accounting / tax ledger / billing | Finance | Store legal/tax identifiers and references only | Finance owns calculations, postings, balances, invoices, and filings where supported |
| Employment / payroll | Workforce / Finance | Corporate may identify governance office holders | Workforce owns employment; Finance owns payroll accounting |
| Documents / evidence files | Document | Store document references and metadata contracts only | Corporate owns the business relationship to evidence, not file storage |
| Workflow / approvals | Gamelan / workflow capability | Publish commands/events and approval requirements | Do not embed a workflow engine in aggregates |

## Existing repository inventory

The current repository is an early Maven multi-module project with:
- `numou-company`: legal entities, company profiles, organization units, plus deprecated Company/Department/Role compatibility models.
- `numou-compliance`: compliance requirement, regulation, audit-log entry, identifiers, and status/action/control value objects.
- `bom`: a corporate BOM.

## M1 implementation status

- Added `LegalEntity` as a separate aggregate associated with canonical `PartyId`.
- Added `LegalEntityId`, `LegalEntityStatus`, jurisdiction-scoped `RegistrationIdentifier`, and `LegalEntityRegistered` domain event.
- Added lifecycle invariant tests for registration prerequisites, jurisdiction matching, suspension/reinstatement, dissolution, and terminal-state behavior.
- Added a direct `numou-ecosystem-domain` dependency to reuse PartyId.
- Added `CompanyProfile` / `CompanyProfileId` for descriptive business profile data, referencing canonical PartyId and optional LegalEntityId.
- Deprecated legacy `Company`, `CompanySettings`, and `CompanyRepository` without removing APIs. Their consumer and persistence migration remains outstanding.

## M2 organization structure implementation status

- Added `OrganizationUnit` and `OrganizationUnitId` as the canonical corporate structure node.
- Added `OrganizationUnitType` for headquarters, branch, division, and department. Subsidiaries remain separate `LegalEntity` aggregates.
- Added `OrganizationHierarchy` pure policy and `OrganizationUnitReference` ancestry snapshots to validate parent-to-root paths, prevent self/cyclic links, and reject cross-Party parentage.
- Parent is stored once on the child; no mutable child-id collection is duplicated.
- Added hierarchy and lifecycle invariant tests.
- Deprecated legacy `Department`, `DepartmentId`, and standalone `BranchId` without deleting compatibility APIs.
- Reparenting requires the application boundary to load a consistent ancestry snapshot and execute with transaction/concurrency protection; stale-snapshot races are not solved by the pure domain policy.

## M3.1 direct ownership implementation status

- Added `OwnershipRegister`, scoped to one `LegalEntityId`, with share-class definitions, authorized share limits, current direct shareholder positions, and append-only change history.
- Added canonical `PartyId` references for shareholders; no parallel shareholder identity model is introduced.
- Added issue, transfer, and cancellation operations with insufficient-balance, authorized-quantity, and same-holder transfer guards.
- Added `ShareQuantity` using bounded `BigDecimal` precision (18 digits, at most 8 fractional digits); no floating-point ownership quantities.
- Added effective-time and recorded-time timestamps. Changes must be applied in non-decreasing effective-time order; retroactive correction/reconstruction is intentionally deferred.
- Added `corporate.ownership.changed` domain events and invariant tests for issue, transfer, cancellation, precision, and authorization limits.
- Added pure `OwnershipAnalysisService` to replay changes at an explicit effective timestamp and calculate direct shareholding by class.
- Added `VotingWeight` per share class, including zero-vote classes; legacy share-class construction defaults to one vote per share.
- Ownership percentages are class-specific; no cross-class aggregation is inferred. Voting control is separately calculated from weighted votes, excluding non-voting shares from the voting denominator.
- Percentages use `BigDecimal`, scale 8, and `HALF_UP` rounding. Results expose the as-of timestamp and total voting units.
- Added analysis tests for class-specific denominators, weighted voting, non-voting shares, historical as-of reconstruction, and invalid history.
- Added effective-dated `LegalEntityRelationship` assertions for parent-subsidiary relationships, distinct from organizational units and shareholding.\n- Added `LegalEntityRelationshipGraph` to validate effective snapshots, reject self-links, duplicate active edges, and cycles, and resolve all legal ancestors without assuming a single parent.\n- This graph is a factual relationship foundation only; it does not infer indirect shareholding, voting control, or beneficial owners. Those require explicit Party-to-LegalEntity mapping and jurisdiction-configurable rules. No universal default threshold is embedded. Share valuation and accounting remain outside Corporate.
- `numou-syirkah` remains the owner of partnership agreements, partner economics, and capital-contribution lifecycle; this register does not duplicate those capabilities.

## Initial findings requiring follow-up

1. Legacy `Company` combines profile, legal registration, tenant/product configuration, security settings, employee count, and branding. `LegalEntity` and `CompanyProfile` now provide focused target models. The repository has no in-repository persistence adapters or usages beyond the legacy repository contract; external consumers and deployed schemas still require inventory before removal.
2. `CompanySettings` is not a migration target as a whole: split tenant limits/isolation into Tenancy, product flags into product capabilities, authentication/session/password policy into Security, branding into Branding, and currency/language defaults into the relevant tenant or localization configuration owner.
3. `domains` must not be copied into CompanyProfile: tenant routing/domain verification belongs to Tenancy or platform ingress. `employeeCount` is derived from Workforce and should not be persisted as corporate profile state. Branding assets belong to a Branding/Asset capability.
4. `Role` contains permission management. Permission definitions and authorization decisions belong to Numou Security; corporate governance offices are distinct from security roles.
5. Legacy `Department` is deprecated in favor of `OrganizationUnit`; manager assignment, cost-centre allocation, and employee lifecycle must be integrated through Workforce/Finance contracts rather than copied into the corporate aggregate.
6. `AuditLogEntry` carries tenant and actor/session/network details and attempts to model shared platform audit. Reuse the canonical audit capability; corporate should publish domain events and retain business evidence references.
7. `ComplianceRequirement` currently uses free-form strings for category, frequency, responsible party, and evidence requirements. Introduce typed contracts only when requirements and compatibility strategy are clear.
8. The root Maven parent references a sibling checkout at `../core/framework/pom.xml`. Verify the published parent/BOM/Foundation artifacts and clean independent build before treating this repository as independently buildable.

## Sequencing
- M0: ownership matrix, architecture guide, repository catalog, parent/build baseline.
- M1: establish LegalEntity as a focused aggregate associated with PartyId.
- M1.5: add CompanyProfile and deprecate the mixed Company API; complete external consumer/schema migration before removal.
- M2: introduce `OrganizationUnit` hierarchy and deprecate legacy Department/Branch identifiers; complete external consumer and persistence migration before removal.
- M3.1: direct legal share register, share classes, and effective-dated share changes.
- M3.2a: direct ownership percentages, effective-date reconstruction, and weighted voting control.
- M3.2b: indirect/beneficial ownership and legal parent-subsidiary control relationships.
- M3.3: governance offices, appointments, mandates, committees, and resolutions.
- M4: compliance applicability, evidence references, assessment lifecycle, and adapters.
- M5: persistence/application/API adapters, contract tests, and independent build verification.
