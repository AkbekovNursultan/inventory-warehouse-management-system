# Requirements and acceptance criteria

## Purpose and stakeholders

The system helps a small trader keep reliable balances for goods stored in several locations, record stock movements, and decide what to reorder. The first case is an electrical-goods business with 250+ product names, two storage locations, and three users. The application is general; electrical goods are sample data. Prices and quantities used for testing are synthetic.

Stakeholders:

- **Administrator (owner):** manages users, catalogue, prices, corrections, and audit history.
- **Manager (employee):** records deliveries and issues, and checks stock.
- **Thesis supervisor and committee:** assess the design and implementation against documented requirements.
- **Other small businesses:** future users whose needs are not assumed to match the first case exactly.

## Functional requirements

| ID | Requirement | Priority | Acceptance criteria |
|---|---|---:|---|
| FR-01 | Users can log in and log out. Passwords are stored only as hashes. | Must | Valid credentials grant access; invalid credentials do not. The stored value is not the submitted password. |
| FR-02 | ADMIN and MANAGER roles are enforced server-side. | Must | A manager cannot call an admin-only operation by changing the browser request. Unauthenticated API calls are rejected. |
| FR-03 | An administrator can list users, create accounts, change roles, and activate/deactivate users. | Must | Only an active ADMIN can manage accounts. Password hashes are never returned. A deactivated user is rejected on the next request. The last active ADMIN cannot be deactivated or demoted. |
| FR-04 | Products have a unique SKU, name, category, unit, specification, minimum level, and archived flag. | Must | Duplicate SKU is rejected. Archived products remain in history and cannot be added to new documents. PIECE values are integral; METRE values may be fractional. |
| FR-05 | Administrators can define storage locations. | Must | Locations can be selected in stock documents; duplicate active names are rejected. |
| FR-06 | A receipt adds goods to a location only when posted. | Must | Draft creation/editing does not change stock. Posting adds every valid line. |
| FR-07 | An issue removes goods and cannot make stock negative. A quick form supports a one-line issue. | Must | Posting fails atomically if any line exceeds available stock. The quick form meets the NFR-04 time target. |
| FR-08 | A transfer moves goods between two locations atomically. | Must | Source and destination differ. Either both balances change or neither does. |
| FR-09 | An administrator can post a stock-count adjustment with a required reason. | Should | User enters the counted quantity; the system records the signed difference and reason. |
| FR-10 | Users can view stock per product, per location, and total, and search/filter it. | Must | Search supports name and code; category filter narrows results; totals equal location balances. |
| FR-11 | The system keeps selling and purchase price history in KGS. | Should | Each price has a type and valid-from date; current price is the latest valid entry. Product view shows current selling price. |
| FR-12 | Alert when total product stock is strictly below its minimum; resolve at or above it. | Must | Behavior is defined below, at, and above minimum. Order list includes a suggested quantity. |
| FR-13 | Key stock, price, product, and user changes are audited. | Must | ADMIN can see actor, time, action, entity, and before/after data for covered changes. |
| FR-14 | Interface supports Russian and English. | Should | Navigation, forms, validation, empty states, and errors have both translations. Student confirmed this pair on 2026-12-09. |
| FR-15 | Users can export stock and goods-to-order lists as CSV. | Could | Export reflects selected filters with clear column names and quantities. |
| FR-16 | Users can import text-layer supplier PDFs with a regular table after reviewing extracted rows. Scanned PDFs are unsupported. | Could | Data is not saved until confirmed; scanned PDF produces a clear unsupported-file message. |

## Stock document lifecycle and rules

```text
DRAFT -> POSTED -> CANCELLED (by posting a linked reversal document)
```

- Drafts can be edited or deleted and do not affect stock.
- Posting is final for the document's values. A correction creates a linked reversal through `cancels_id`, or an adjustment with a reason.
- Every document stores its creator, creation time, poster, and posting time.
- Receipt, issue, and transfer line quantities are positive; document type determines signed effects. Adjustment records the signed difference between counted and recorded stock.
- Quantity is never edited directly through a product or balance form.
- Posting is one database transaction. If validation or a write fails, document, balances, alerts, and audit event all roll back.
- Balances never go negative. A transfer has different source/destination locations. Quantities are positive except a signed adjustment difference; PIECE values are whole numbers.
- A posted document's effects are immutable. Reversal preserves the original and records the opposite effect.

## Non-functional requirements

| ID | Quality target | Acceptance evidence |
|---|---|---|
| NFR-01 Performance | Stock list for 1,000 products and two locations returns below 500 ms at p95 with 10 concurrent users. | Load test on deployed environment; report setup, data set, and percentiles. |
| NFR-02 Data integrity | For each product/location, balance equals signed effects of posted lines. No posting makes stock negative. | Reconciliation after normal and concurrent operations, including simultaneous first receipts. |
| NFR-03 Security | All routes except login require valid credentials; roles enforced; passwords hashed; inactive users lose access immediately; input validated; OWASP Top Ten risks reviewed. | Positive/negative API authorization cases and documented risk review. Refresh uses a valid refresh-token credential. |
| NFR-04 Usability | New user posts ten-line receipt without help within 5 minutes; one-line issue ≤30 seconds; mean SUS ≥68. | Timed sessions and SUS questionnaires; report participant count and method. |
| NFR-05 Responsive/accessibility | Main flows work at 360 px; forms have labels, keyboard access, visible focus, sufficient contrast, and clear errors. | Viewport review and keyboard/form accessibility checklist. |
| NFR-06 Recoverability | Daily database backup is produced and one restore is demonstrated. | Backup/restore log and data consistency check after restore. |
| NFR-07 Maintainability | Code is separated into modules/layers; schema uses versioned migrations; critical flows have automated checks. | Repository structure, migration history, CI results, and linked checks in `traceability.md`. |

## First prototype scope

For the first pre-defense prototype, prioritize login and roles, catalogue, locations needed by stock operations, and one receipt-document flow. Later iterations add issue, transfer, reversal, alerts, price history, full audit coverage, responsive UI, wider checks, deployment, and evaluation.
