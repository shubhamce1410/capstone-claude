# Design Review - EPMCDMETST-78847 (Product detail endpoint)

Reviewed: `architecture.md` (commit cf4b59a) against approved `requirements.md`, plus `ProductController`, `ProductService`, `Product`, `application.properties`, existing tests and `ProductDetail.jsx`.

## Findings

| ID | Severity | Area | Risk or gap | Recommendation |
|---|---|---|---|---|
| F-1 | MINOR | Requirement coverage (FR-5, AC-2, AC-3) | Requirements say the error JSON contains `message`, but `application.properties` has no `server.error.include-message`, so Spring Boot returns an empty `message`. The design notes this (sections 6, 10) but does not say whether an empty `message` satisfies FR-5. NFR-2 is met either way. | Record that "standard error JSON" means the default Spring body, with `message` present but possibly empty. Tests assert `status`, `error` and `path` only. |
| F-2 | MINOR | Edge cases (FR-3, FR-4) | `Long` conversion accepts `+1` and `007`, which resolve to id 1 and return 200. Clarification 1 ("parses as a Long") allows this, but the design and tests do not mention it. | Accept as designed. Optionally add one test documenting it. No code change. |
| F-3 | MINOR | Fit with existing code (FR-6) | `GET /api/products/category` (no id) changes from 404 to 400. The design documents it, but the regression tests (section 11) do not cover it. `/api/products/category/abc` already returns 400, so the behaviour is consistent. | Add one MockMvc assertion pinning the new 400 behaviour so the change is deliberate. |
| F-4 | MINOR | Conventions | The `Product` entity sits in the root package `org.ecom.productcatalog`, not in `model`. The design's snippets omit imports, so the implementer could pick the wrong package. | Note in implementation that `org.ecom.productcatalog.Product` is the correct import. Do not move the class (out of scope). |
| F-5 | MINOR | End-to-end usability | `ProductDetail.jsx` exists but no route renders it (grep finds no `Route` or `products/:id`). Shoppers still cannot reach the page after this story. The requirements make this out of scope. | Raise a follow-up Jira story for the front-end route. State this under Known Limitations in the PR. |
| F-6 | MINOR | Documentation consistency | Requirements suggest correcting docs. The design (risk table) says no doc change is needed. `CLAUDE.md` also says `include-message=always` is a local-dev setting, but it is not in `application.properties`. | Leave `CLAUDE.md` as is in this story. Add the include-message discrepancy to Known Limitations. |
| F-7 | MINOR | Test approach | Section 11 plans `@WebMvcTest` and `@SpringBootTest`. The repo already has `ProductControllerIT` and `ProductPaginationTest` patterns. The 85% gate needs the new service and controller lines covered. | Reuse the existing test style and seeded data. Include a seeded-id 200 test checking `category.name` for AC-6. |

No BLOCKER or MAJOR findings. The design is sound, minimal and backward compatible. It uses the existing layers, adds no dependencies and keeps the logic in the backend.

## Proposed design decisions

| Decision | Decision text | Resolves | Changes architecture.md? |
|---|---|---|---|
| D-1 | Treat an empty `message` in Spring's default error JSON as compliant with FR-5. Tests assert `status`, `error` and `path` only. | F-1 | no (the design already says this; the architect may add one clarifying sentence) |
| D-2 | Accept `+1` and leading-zero ids as valid Longs. Add one optional test documenting it. | F-2 | no |
| D-3 | Add a regression test pinning `GET /api/products/category` as 400, plus the existing `category/abc` case. | F-3 | no |
| D-4 | Import `org.ecom.productcatalog.Product`. Do not relocate the entity. | F-4 | no |
| D-5 | Create a follow-up story for the missing `/products/:id` route and list it under PR Known Limitations. | F-5 | no |
| D-6 | Make no `CLAUDE.md` change in this story. Record the include-message discrepancy under Known Limitations. | F-6 | yes (small: reconcile risk-table row 4 with the requirements note) |
| D-7 | Follow the existing test conventions and add a seeded 200 test asserting the AC-6 fields. | F-7 | no |

## Traceability

| Requirement | Design coverage | Status |
|---|---|---|
| FR-1, FR-2, AC-1, AC-6 | `@GetMapping("/{id}")`, entity JSON, section 7 | Covered |
| FR-3, AC-2, AC-4 | `Optional.empty` -> 404, no range rule | Covered |
| FR-4, AC-3, AC-5 | `@PathVariable Long` type mismatch -> 400 | Covered (see F-2) |
| FR-5 | Default Spring error handling | Covered (see F-1) |
| FR-6, AC-7 | Segment count, literal precedence, regression tests | Covered (see F-3) |
| NFR-1 | Entity JSON reused, no front-end or CORS change | Covered |
| NFR-2 | Fixed generic 404 text, default stacktrace suppression | Covered |
| NFR-3 | Test approach, section 11 | Covered (see F-7) |
| NFR-4 | No dependencies, no front-end edits | Covered |

## Agreed design decisions

The user accepted all decisions as proposed. Each was checked against `architecture.md` (section 14 and the cited sections) at commit e4c5bb9.

| Decision | Agreement | Applied in commit | Verified in architecture.md |
|---|---|---|---|
| D-1 | Agreed as proposed | e4c5bb9 | Yes: section 11a (empty `message` is FR-5 compliant), section 11 (assert `status`, `error`, `path`) |
| D-2 | Agreed as proposed | e4c5bb9 | Yes: section 11a, optional test in section 11 |
| D-3 | Agreed as proposed | e4c5bb9 | Yes: section 11 regression bullet pins `GET /api/products/category` as 400 and `category/abc` |
| D-4 | Agreed as proposed | e4c5bb9 | Yes: section 11a (`org.ecom.productcatalog.Product`, no relocation) |
| D-5 | Agreed as proposed | e4c5bb9 | Yes: section 13 (follow-up story for the missing route) |
| D-6 | Agreed as proposed | e4c5bb9 | Yes: section 10 risk rows 4 and 5 reconciled, section 13 records the include-message discrepancy, `CLAUDE.md` untouched |
| D-7 | Agreed as proposed | e4c5bb9 | Yes: section 11 (existing test style, seeded 200 test asserting `category.name`) |

No decision is missing or incorrectly reflected.

## Verdict

**APPROVED.** There are no blockers. All seven design decisions were agreed and applied in `architecture.md` (commit e4c5bb9), so no changes remain open.
