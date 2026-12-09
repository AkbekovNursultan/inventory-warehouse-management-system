# ADR-002: Change stock through posted documents

- **Status:** Accepted for the first version
- **Date:** 2026-12-09

## Context

Direct balance edits lose the reason, actor, and history for a stock change. Multi-line receipts and transfers must apply completely or not at all. The thesis also requires balances to be reconciled against posted document effects.

## Decision

Represent receipts, issues, transfers, adjustments, and reversals as documents. Drafts do not change stock. Posting validates and applies all effects in one database transaction, stores an audit event, and updates alerts. Balances are maintained as a transactional projection and reconciled against posted effects.

## Consequences

- Each stock movement is traceable to a document and actor.
- A failed line prevents partial posting.
- Reversals preserve the original and record a correction explicitly.
- Posting needs locking/upsert behavior and concurrency verification.
- Reconciliation is needed to detect drift between balances and document history.

## Alternatives considered

- **Direct balance editing:** rejected because it cannot provide a reliable movement history or reconciliation evidence.
- **Calculate every balance only by scanning the ledger:** retained as the reconciliation source, but not as the main list-query path because stock-list performance is measurable in the proposal.
