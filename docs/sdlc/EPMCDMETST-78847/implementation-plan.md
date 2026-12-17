# Implementation Plan - EPMCDMETST-78847 (Product detail endpoint)

Sources: `requirements.md`, `architecture.md` (e4c5bb9), `design-review.md` (f440724, D-1..D-7 agreed).
Scope: backend only (`ecom-project/`). No front-end, dependency, entity, CORS or `CLAUDE.md` change (NFR-4, D-6).
Base path for backend files: `ecom-project/src/main/java/org/ecom/productcatalog/` (main) and `ecom-project/src/test/java/org/ecom/productcatalog/` (test).

Note: `Product.java` sits in the `model/` directory but declares `package org.ecom.productcatalog;`. Import `org.ecom.productcatalog.Product` and do not move it (D-4).

## Tasks (ordered by dependency, then priority)

| ID | Pri | Layer | Task | Files | FR / AC | Depends on | Effort |
|---|---|---|---|---|---|---|---|
| T-1 | P1 | Backend (`ecom-project/`) | Add `Optional<Product> getProductById(Long id)` to `ProductService`, delegating to `productRepository.findById(id)`. Add `java.util.Optional` import if missing. | `main/service/ProductService.java` | FR-1, FR-2, FR-3 | none | S |
| T-2 | P1 | Backend (`ecom-project/`) | Add `@GetMapping("/{id}") public Product getProductById(@PathVariable Long id)` to `ProductController`; `orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"))`. Fixed generic message, no id/class in text. No range check, no `@ControllerAdvice`, no DTO. CORS annotation untouched. | `main/controller/ProductController.java` | FR-1..FR-5, NFR-1, NFR-2, AC-1..AC-6 | T-1 | S |
| T-3 | P1 | Backend (`ecom-project/`) | Unit tests for service (Mockito, style of `ProductServiceTest`): `getProductById` returns present Optional when repository finds it; returns empty when not found. | `test/service/ProductServiceTest.java` | FR-2, FR-3, NFR-3 | T-1 | S |
| T-4 | P1 | Backend (`ecom-project/`) | MockMvc controller/integration tests for the endpoint (style of `ProductControllerIT`, seeded data, D-7): (a) seeded id returns 200 with `id`, `name`, `description`, `price`, `imageUrl`, `category.name` (AC-1, AC-6); (b) 999999, 0, -1 return 404 (AC-2, AC-4); (c) `abc`, `1.5`, `99999999999999999999` return 400 (AC-3, AC-5). Error-body assertions check `status`, `error`, `path` only; do not assert `message` (D-1). | `test/controller/ProductControllerIT.java` (or new `ProductDetailIT.java` if the existing class does not fit) | FR-1..FR-5, AC-1..AC-6 | T-2 | M |
| T-5 | P2 | Backend (`ecom-project/`) | Regression tests (AC-7, FR-6, D-3): list `GET /api/products` still paged; `category/{id}` still works and is not captured by `/{id}`; `GET /api/categories` still 200; `category/abc` is 400; `GET /api/products/category` (no id) pinned as 400. Reuse existing tests where they already cover list/category/categories; add only the missing assertions. Do not weaken existing tests. | `test/controller/ProductControllerIT.java` / `ProductPaginationTest.java` | FR-6, AC-7 | T-2 | S |
| T-6 | P3 | Backend (`ecom-project/`) | Optional test documenting that `+1` and `007` parse as Long and return 200 for id 1 (D-2). | same test class as T-4 | FR-4 (edge), D-2 | T-2 | XS |
| T-7 | P2 | Backend (`ecom-project/`) | Run `mvnw.cmd clean verify`; confirm all tests pass and read JaCoCo report (`ecom-project/target/site/jacoco/`) to confirm new service and controller lines are covered. Write `implementation-notes.md` (Step 5 artifact) recording that no dependencies were added, the D-4 import, and Known Limitations (D-5, D-6, `category` no-id 400). | `docs/sdlc/EPMCDMETST-78847/implementation-notes.md` (no source) | NFR-3, NFR-4 | T-3, T-4, T-5, T-6 | S |

Frontend tasks: none by design (NFR-4). `ProductDetail.jsx` is verified unchanged (`git diff` shows no `ecom-front/` changes).
Follow-up Jira story for the missing `/products/:id` route (D-5) is a human/process action, not a code task; list it in PR Known Limitations.

Task count: 7 (P1: 4, P2: 2, P3: 1). Backend: 7. Frontend: 0.

## Blocked tasks

| Task | Blocked until | Why |
|---|---|---|
| T-2 | T-1 | Controller calls `productService.getProductById`; will not compile without it |
| T-3 | T-1 | Tests the new service method |
| T-4 | T-2 | Needs the endpoint to exist |
| T-5 | T-2 | Verifies `/{id}` does not disturb existing routes; `category` (no id) pin depends on the new mapping |
| T-6 | T-2 | Needs the endpoint |
| T-7 | T-3, T-4, T-5, T-6 | Coverage and full-build check need all code and tests in place |

Blocked count: 6 (T-1 is the only unblocked task). T-3 and T-4/T-5/T-6 can proceed in parallel once their predecessors finish.

## Dependency graph and critical path

```
T-1 -> T-2 -> T-4 -> T-7
T-1 -> T-3 ------> T-7
      T-2 -> T-5 -> T-7
      T-2 -> T-6 -> T-7
```
No cycles (every edge goes to a higher-numbered task). Critical path: T-1 -> T-2 -> T-4 -> T-7.

## Unit-test tasks for Step 5
T-3 (service unit tests), T-4 (endpoint MockMvc tests), T-5 (regression), T-6 (optional edge).
Code and tests are written together in Step 5; tests are never weakened or deleted to meet the gate.

## Verification outline for Step 7
1. `./mvnw clean verify` in `ecom-project/` passes with zero failures (report any failure verbatim).
2. JaCoCo report: overall coverage >= 85% (`pipeline-config.md`); new `ProductService.getProductById` and `ProductController.getProductById` lines covered.
3. Manual or MockMvc check of the API contract: 200 (seeded id), 404 (999999, 0, -1), 400 (`abc`, `1.5`, overflow); error JSON contains `status`, `error`, `path`; no stack trace or class names (NFR-2).
4. Regression: list, `category/{id}`, `/api/categories` unchanged; `/api/products/category` is 400.
5. Confirm no changes under `ecom-front/`, no `pom.xml` change, no `CLAUDE.md` change.
6. Front end sanity (optional): `npm run lint` and `npm test` in `ecom-front/ecom-catalog-react/` unaffected.

## Definition of Done
- T-1..T-7 complete; all tests green; coverage >= 85% per JaCoCo, read by tester agent.
- AC-1..AC-7 each traced to at least one passing test.
- Only `ProductService`, `ProductController`, test files and docs changed; no new dependencies; no front-end diff.
- Code review (Step 6) returns no open Blocker/Critical findings.
- PR body has Summary, Changes Made, Test Evidence, Known Limitations (missing front-end route D-5; `include-message` discrepancy D-6; `category` no-id now 400), Reviewer Checklist.

## Traceability (requirement to task)
| Requirement | Tasks |
|---|---|
| FR-1, FR-2, AC-1, AC-6 | T-1, T-2, T-3, T-4 |
| FR-3, AC-2, AC-4 | T-1, T-2, T-4 |
| FR-4, AC-3, AC-5 | T-2, T-4, T-6 |
| FR-5 | T-2, T-4 |
| FR-6, AC-7 | T-5 |
| NFR-1, NFR-4 | T-2, T-7 (no front-end diff) |
| NFR-2 | T-2, T-4 |
| NFR-3 | T-3..T-7 |
