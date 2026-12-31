# Numou Corporate

Reusable corporate-domain capabilities for legal entities, organization structures, ownership, governance, and corporate compliance.

Numou Corporate is a bounded capability in the Numou ecosystem. It complements (and does not replace) Foundation, Identity, Tenancy, Security, Workforce, Finance, Document, and workflow services.

## Scope

- Legal entity and company profile
- Corporate hierarchy, branches, and organizational units
- Direct ownership, legal-entity relationships, and a foundation for beneficial-ownership analysis
- Directors, officers, committees, mandates, and resolutions
- Corporate compliance obligations, assessments, and evidence references

## Non-goals

- Party/person identity, contacts, and credentials
- Tenant lifecycle or tenant isolation
- Authentication, authorization, roles, or permissions
- Employee lifecycle, employment, payroll, or workforce assignments
- Accounting, billing, treasury, or financial statements
- Document byte storage or workflow engine implementation

Reuse canonical Numou contracts and reference their identifiers. In particular, use `Party` / `PartyId` from `numou-ecosystem-domain` for people and organizations; do not create a parallel identity registry. `LegalEntityId` identifies the corporate legal-registration record and is not interchangeable with PartyId or TenantId. The application boundary validates that a referenced Party exists and is an organization.

## Repository layout

- `numou-company` — legal-entity, company-profile, organization-unit, and direct ownership domain. `OwnershipRegister` owns legal share classes, direct shareholder positions, and effective-dated issue/transfer/cancellation history; `OwnershipAnalysisService` calculates per-class ownership percentages and weighted voting control at an explicit as-of timestamp. `BeneficialOwnershipAnalysisService` traverses explicitly normalized effective-dated economic ownership edges through canonical Party-to-LegalEntity associations, retaining each ownership path and applying an explicit jurisdiction/version-specific threshold to verified individual Parties. Unmapped shareholders produce an incomplete result rather than an assumed identity. The service does not infer indirect voting or contractual control. `LegalEntityRelationship` and `LegalEntityRelationshipGraph` model effective-dated parent-subsidiary assertions separately from shareholding and organizational units, validate acyclic snapshots, and resolve all legal ancestors. Beneficial ownership is not inferred by this relationship graph. Legacy `Company` and `CompanyRepository` remain deprecated compatibility contracts pending consumer and persistence migration.
- `numou-compliance` — initial corporate compliance domain baseline.
- `bom` — dependency alignment for corporate artifacts.
- `docs/DOMAIN-CAPABILITY-MATRIX.md` — capability ownership and migration sequence.
- `docs/ARCHITECTURE.md` — domain concepts, boundaries, layering, and integration rules.
- `AGENTS.md` — concise repository policies for contributors and coding agents.

The current modules are an early domain baseline. Legacy models include mixed responsibilities and are retained only for compatibility; do not treat every legacy field as part of the target domain model.

## Build

The root POM currently references the Numou framework parent from a sibling checkout at `../core/framework/pom.xml`. Build verification therefore depends on the matching Numou parent and Foundation artifacts being available. Verify a clean independent build against published artifacts before declaring the repository independently buildable.

## Development

Read [AGENTS.md](AGENTS.md), [the capability matrix](docs/DOMAIN-CAPABILITY-MATRIX.md), and [the architecture guide](docs/ARCHITECTURE.md) before adding capabilities. Changes should preserve bounded-context ownership, include invariant and contract tests, and document migration impact.
