# Numou Corporate

Reusable corporate-domain capabilities for legal entities, organization structures, ownership, governance, and corporate compliance.

Numou Corporate is a bounded capability in the Numou ecosystem. It complements (and does not replace) Foundation, Identity, Tenancy, Security, Workforce, Finance, Document, and workflow services.

## Scope

- Legal entity and company profile
- Corporate hierarchy, branches, and organizational units
- Ownership and beneficial ownership relationships
- Directors, officers, committees, mandates, and resolutions
- Corporate compliance obligations, assessments, and evidence references

## Non-goals

- Party/person identity, contacts, and credentials
- Tenant lifecycle or tenant isolation
- Authentication, authorization, roles, or permissions
- Employee lifecycle, employment, payroll, or workforce assignments
- Accounting, billing, treasury, or financial statements
- Document byte storage or workflow engine implementation

Reuse canonical Numou contracts and reference their identifiers. In particular, use PartyId for people and organizations represented by the shared Party foundation; do not create a parallel identity registry.

## Repository layout

- `numou-company` — initial company and organization domain baseline.
- `numou-compliance` — initial corporate compliance domain baseline.
- `bom` — dependency alignment for corporate artifacts.
- `docs/DOMAIN-CAPABILITY-MATRIX.md` — capability ownership and migration sequence.
- `docs/ARCHITECTURE.md` — domain concepts, boundaries, layering, and integration rules.
- `AGENTS.md` — concise repository policies for contributors and coding agents.

The current modules are an early domain baseline. Their existing models include mixed responsibilities that are documented for incremental consolidation; do not assume every legacy field is part of the intended target model.

## Build

The root POM currently references the Numou framework parent from a sibling checkout at `../core/framework/pom.xml`. Build verification therefore depends on the matching Numou parent and Foundation artifacts being available. Verify a clean independent build against published artifacts before declaring the repository independently buildable.

## Development

Read [AGENTS.md](AGENTS.md), [the capability matrix](docs/DOMAIN-CAPABILITY-MATRIX.md), and [the architecture guide](docs/ARCHITECTURE.md) before adding capabilities. Changes should preserve bounded-context ownership, include invariant and contract tests, and document migration impact.
