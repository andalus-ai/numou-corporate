# Repository agent guide

This file is the concise entry point for work in `numou-corporate`.

## Before changing code
1. Read `docs/DOMAIN-CAPABILITY-MATRIX.md` and `docs/ARCHITECTURE.md`.
2. Inspect the existing Numou Foundation, Identity, Tenancy, Security, Finance, and Workforce contracts before adding a type or capability.
3. Prefer extending an existing public contract over introducing parallel identifiers, value objects, or infrastructure.
4. Keep changes within the owning bounded context. Do not move unrelated capabilities here.

## Ownership rules
- Corporate owns legal-entity/company records, corporate relationships, organizational structures, and corporate governance.
- Identity owns people/principals and identity lifecycle. Reuse Party/PartyId and existing contact/address contracts.
- Tenancy owns tenant lifecycle, tenant context, and tenant isolation.
- Security owns authentication, authorization, roles, permissions, and access policy.
- Workforce owns employees, employment relationships, positions as workforce assignments, and HR lifecycle.
- Finance owns accounting, billing, treasury, and financial statements.
- Compliance owns corporate obligations and evidence only where the obligation is corporate in scope; shared audit infrastructure must be reused, not duplicated.

## Engineering rules
- Keep domain, application, and adapter concerns separate as modules mature.
- Domain code must not depend on persistence, web frameworks, or vendor SDKs.
- Use stable domain identifiers and explicit tenant context at application boundaries; do not invent tenant isolation inside aggregates.
- Prefer immutable value objects, explicit state transitions, invariant checks, and domain events for meaningful changes.
- Avoid god aggregates, generic stringly-typed fields, duplicated audit models, and speculative abstractions.
- Add tests for invariants, lifecycle transitions, tenant boundaries, and public contracts.
- Update this catalog when adding or moving a module or capability.

## Delivery
- Make focused, reviewable changes on a feature branch and open a pull request.
- Report build/test evidence honestly. Do not claim a build passed unless it was run and its result inspected.
- Preserve compatibility where possible; document breaking changes and migration steps.
