# Code Review - EPMCDMETST-78847 (Product detail endpoint)

Reviewer: code-review (Step 6). Branch `feature/EPMCDMETST-78847`, commits 81ff4a9..541e271 over baseline 46c3a12. Read-only review; no application or test code was changed.
Independently verified: `./mvnw clean verify` on JDK 21.0.13 (BUILD SUCCESS, 51 tests, 0 failures/errors/skipped; baseline 29), JaCoCo CSV re-summed (lines 108/130 = 83.1%), `git diff master...HEAD` for `ecom-front/`, `.claude/`, `pom.xml`, `CLAUDE.md` (all empty).

Scope of change: `ProductService.getProductById` (+5), `ProductController` `GET /{id}` (+6), 22 new tests in 3 files, SDLC docs.

## Verdict: **APPROVE**
No Blocker, Critical or Major findings. Minor and Nit items below are optional.

## 7 review areas
| Area | Question | Result | Notes |
|---|---|---|---|
| Correctness | Does the code meet FR-1..FR-6 / AC-1..AC-7? | ✅ | `@GetMapping("/{id}")` + `Optional` -> 404 via `ResponseStatusException`; `Long` binding gives 400 for `abc`, `1.5`, overflow; 0/-1 look up and 404. `category/{id}` is two segments, not captured (test `categoryPathNotCapturedByIdMapping`). `+1`/`007` accepted as documented (D-2). |
| Security | Any leakage or new attack surface? | ✅ | Fixed generic 404 text, no id/class in message; real-server test asserts no `trace`, no `org.springframework`, no `Exception` in body (NFR-2). Read-only endpoint, no injection (JPA `findById`), CORS annotation untouched. |
| Error handling | Are failure paths mapped to correct statuses? | ✅ | 404 and 400 verified over real HTTP including body `status/error/path`. Unexpected errors fall to Spring default 500. See M-1 on client-visible `message`. |
| Test coverage | Are new lines and ACs covered? | ✅ | New service and controller lines 100% covered; every AC traced to a passing test; no existing test weakened. Overall 83.1% vs 85% gate is pre-existing (see note below). |
| Code clarity | Is it readable and consistent? | ✅ | Minimal, mirrors existing style and the architecture snippet exactly. Minor test nits N-1, N-2. |
| DRY | Duplicated logic, existing helper ignored? | ✅ | Reuses `productRepository.findById`; no filtering/sorting added; `App.jsx` in-browser filtering untouched and unrelated. Slight overlap between the two new test classes (N-3). |
| Dependency safety | New or risky dependencies? | ✅ | None added; see summary. |

## Findings
| ID | Area | Severity | File:line | Issue | Recommendation |
|---|---|---|---|---|---|
| M-1 | Error handling | Minor | `ProductController.java:45-48` (behaviour) | `"Product not found"` is never visible to clients: `server.error.include-message` is not set, so the JSON `message` is empty. `CLAUDE.md` states it is set locally. Already recorded as D-1/D-6 and in Known Limitations. | No code change. Keep in PR Known Limitations; fix the `CLAUDE.md` / properties discrepancy in a separate change. |
| M-2 | Correctness | Minor | `ProductController.java:45` (routing) | `GET /api/products/category` (no id) now returns 400 instead of 404. Deliberate, pinned by test (D-3). | Accept; keep in Known Limitations. |
| N-1 | Code clarity | Nit | `ProductDetailTest.java:38` | `assertFalse(p.getName() == null)` inside a helper is an odd sanity check; `assertNotNull` is clearer. | Optional. |
| N-2 | Code clarity | Nit | `ProductDetailErrorBodyTest.java:183` | `HttpClient.newHttpClient()` is created per call with no timeout. | Optional: shared client/timeout. |
| N-3 | DRY | Nit | `ProductDetailTest` vs `ProductDetailErrorBodyTest` | Same 404/400 id matrix appears in both classes (status only vs status+body). Justified by MockMvc not rendering `/error` bodies (documented). | Optional; no action needed. |
| N-4 | Plan compliance | Nit | tests | T-4/T-5/T-6 placed in new classes rather than `ProductControllerIT`; documented deviation (Surefire skips `*IT`). | Accept. |
| I-1 | Test coverage | Info (not a finding) | JaCoCo totals | Line coverage 83.1% (108/130) is below the 85% gate. Baseline was 82.7%; the story raised it. Missed lines are all pre-existing: `Product` 10, `model.Category` 10, `EcomProjectApplication` 2 (none in new code). The gate is enforced by the tester agent in Step 7, not by review; the change itself is fully covered and no coverage-padding tests were added (correct). | Step 7 must report the gate honestly (likely FAIL unless the owner decides how to handle pre-existing gaps). |

Not raised: pre-existing frontend failures (`productsApi.test.js` `vi` undefined, 6 lint errors) and the pom JaCoCo plugin version warning; both exist at baseline and are outside this story.

## Plan compliance
| Check | Result | Evidence |
|---|---|---|
| T-1 service method | ✅ | 81ff4a9, `Optional<Product> getProductById` delegating to `findById` |
| T-2 controller endpoint | ✅ | 2c7b6e4, matches plan: generic message, no range check, no advice/DTO |
| T-3 service unit tests | ✅ | 191da8f, found/empty |
| T-4 endpoint tests | ✅ | `ProductDetailTest` + `ProductDetailErrorBodyTest` (deviation N-4) |
| T-5 regression tests | ✅ | list, `category/{id}`, categories, `category/abc` 400, `category` 400 |
| T-6 `+1`/`007` test | ✅ | two tests |
| T-7 verify + notes | ✅ | implementation-notes.md; numbers reproduced independently |
| Nothing outside plan | ✅ | diff is 2 main files, 3 test files, docs only |
| Commit format | ✅ | all `feat/test/docs(EPMCDMETST-78847): ...` |
| Protected paths untouched | ✅ | no change in `ecom-front/`, `.claude/`, `CLAUDE.md`, `pom.xml` |
| KI-1..KI-3 untouched / zero new failures | ✅ | `docs/KNOWN-ISSUES.md` does not exist in the repo (cannot be consulted); 0 failures vs baseline 0; all 29 baseline tests still pass |
| Backend-only, front end unchanged | ✅ | `git diff master...HEAD -- ecom-front` is empty |

## Dependency safety
- Backend: `pom.xml` unchanged vs master. No new dependency; no explicit version overrides beyond the parent (Spring Boot 3.4.4). Existing JaCoCo plugin lacks a version (pre-existing Maven warning, not this story).
- Frontend: `npm audit` skipped, as the front end and `package*.json` are unchanged by this branch.
