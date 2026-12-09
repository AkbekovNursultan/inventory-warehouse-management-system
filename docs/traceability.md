# Requirements traceability

This matrix links each preliminary requirement to its module, acceptance evidence, planned verification case, and evaluation status. Planned checks have not yet been implemented or run.

| ID | Component | Feature / acceptance evidence | Planned verification case | Evaluation status |
|---|---|---|---|---|
| FR-01 | auth | Login/logout; only a password hash persisted | AUTH-01 valid login; AUTH-02 bad password; inspect stored hash | Implemented in source; awaiting verification |
| FR-02 | auth | ADMIN and MANAGER permissions enforced by API | AUTH-03 unauthenticated request rejected; AUTH-04 manager denied admin action | Implemented in source; awaiting verification |
| FR-03 | auth | ADMIN creates, deactivates, and updates users | AUTH-05 user lifecycle; AUTH-06 inactive account denied immediately | Implemented in source; awaiting verification |
| FR-04 | catalog | Unique SKU, name, category, unit, specification, minimum; archive/history; PIECE integral and METRE fractional | CAT-01 validation; CAT-02 archive/history; CAT-03 unit precision | Not implemented |
| FR-05 | locations | ADMIN defines storage locations | LOC-01 create/list; duplicate name rejected | Not implemented |
| FR-06 | documents, stock | Receipt draft has no effect; posting adds lines to one location | DOC-01 draft unchanged; DOC-02 posted receipt updates balance | Not implemented |
| FR-07 | documents, stock | Issue cannot make balance negative; quick one-line issue | DOC-03 negative balance rejected atomically; UI-01 timed task | Not implemented |
| FR-08 | documents, stock | Transfer between distinct locations is atomic | DOC-04 transfer conservation; DOC-05 same location rejected | Not implemented |
| FR-09 | documents, stock | ADMIN adjustment requires reason; records counted amount as signed difference | DOC-06 adjustment delta and audit reason | Not implemented |
| FR-10 | catalog, stock | Search/filter by name, SKU, category; show per-location and total balance | CAT-04 search/filter; PERF-01 inventory-list response | Not implemented |
| FR-11 | pricing | SELLING and PURCHASE history in KGS; product shows current selling price | PRICE-01 historic and current price selection | Not implemented |
| FR-12 | alerts | Open below total minimum, resolve at/above, show order list | ALERT-01 boundary; ALERT-02 resolution; ALERT-03 suggested quantity | Not implemented |
| FR-13 | audit | Record actor, time, action, entity, before/after for key changes | AUDIT-01 verify events after key changes | Not implemented |
| FR-14 | frontend, i18n | Interface strings in Russian and English | UI-02 switch locale and inspect main flows | Language pair confirmed; UI not implemented |
| FR-15 | catalog, stock | Export stock and order list to CSV | EXPORT-01 headers, encoding, quantities, filters | Optional; not implemented |
| FR-16 | imports | Review text-layer supplier PDF rows before save; reject scanned PDFs | IMPORT-01 review-before-save; IMPORT-02 scanned-PDF error | Optional; not implemented |
| NFR-01 | catalog, stock, deploy | 1,000 products × 2 locations; p95 <500 ms at 10 concurrent users | PERF-01 deployed load test | Not measured |
| NFR-02 | documents, stock | Balance equals posted effects; no negative stock; concurrent posting remains consistent | INT-01 reconciliation; CONC-01 simultaneous first receipts; CONC-02 concurrent issues | Not implemented |
| NFR-03 | auth, all APIs | Auth, role checks, active state, validation, secret protection, OWASP review | AUTH-02…06; SEC-01 negative/input cases; risk review | Code added; not verified |
| NFR-04 | frontend | Ten-line receipt ≤5 min; one-line issue ≤30 sec; mean SUS ≥68 | UX-01/02 timed tasks; UX-03 SUS | Not evaluated |
| NFR-05 | frontend | Main flows work at 360 px; labels, keyboard access, focus, contrast, clear errors | A11Y-01 keyboard/form review; VIEW-01 360 px review | Not verified |
| NFR-06 | deploy | Daily backup and one demonstrated restore | OPS-01 backup; OPS-02 restore and compare | Not implemented |
| NFR-07 | all modules, CI | Modules separated; migrations only; critical flows have automated checks | CI-01 Maven verify; MIG-01 clean DB migration; workflow tests | Scaffold and V1 exist; not run |

## Initial prototype acceptance checklist

- [ ] User signs in; invalid credentials and inactive accounts are rejected.
- [ ] Server enforces ADMIN and MANAGER permissions.
- [ ] Catalogue search works; archived items cannot be used in new documents.
- [ ] Receipt can be drafted and posted; only posting changes stock.
- [ ] Posted document and stock are stored in PostgreSQL.
- [ ] Main flow works at mobile width and has Russian and English strings.
- [ ] Architecture and demo instructions match the running prototype.

## Evaluation evidence to collect later

For each implemented requirement, record version, environment, case, expected and actual result, and defects/fixes. Performance, backup recovery, and user-usability results must come from real runs; they cannot be inferred from source code or a demo.
