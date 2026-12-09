# Requirements traceability

Evaluation results will be filled in as implementation and testing proceed.

| Requirement | Component | Feature / evidence | Test case | Evaluation |
|---|---|---|---|---|
| FR-01 Login/logout and password hashes | auth | Planned initial prototype | Planned | Not started |
| FR-02 ADMIN and MANAGER roles enforced by server | auth | Roles seeded in V1; enforcement planned | Planned | Not started |
| FR-04 Product catalogue and archive | catalog | Planned initial prototype | Planned | Not started |
| FR-05 Storage locations | locations | Planned | Planned | Not started |
| FR-06 Receipt changes stock only on posting | documents, stock | Planned first stock flow | Planned | Not started |
| NFR-02 Posted-line reconciliation and no negative stock | stock, documents | Transactional posting and reconciliation planned | Planned | Not started |
| NFR-07 Modular code and versioned migrations | all modules | Modular package baseline; Flyway V1 | CI build | In progress |
