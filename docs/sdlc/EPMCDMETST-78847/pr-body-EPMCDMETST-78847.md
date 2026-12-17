## Summary
Adds `GET /api/products/{id}` to the Spring Boot backend (EPMCDMETST-78847): `200` with the product, `404` for an unknown id, `400` for a non-numeric or overflowing id. Backend only; the front end is unchanged. Code review verdict: APPROVE. Test report verdict: PASS.

## Changes Made
- `ProductService.getProductById` returning `Optional<Product>` (delegates to `findById`).
- `ProductController` `@GetMapping("/{id}")`: 404 via `ResponseStatusException` with a fixed generic message; `Long` binding yields 400 for non-numeric and overflowing ids.
- New tests: service unit tests, endpoint tests (status and real-HTTP error body), regression tests for the list, `category/{id}`, `categories` and `category/abc` routes, and `ProductCategoryEntityTest` (Product/Category entity behaviour tests added to close the coverage gate, see Known Limitations).
- README documents the endpoint and that JDK 21 is required to build; CHANGELOG entry under Unreleased.
- SDLC artifacts in `docs/sdlc/EPMCDMETST-78847/`.
- No change to `pom.xml`, `ecom-front/`, `.claude/` or `CLAUDE.md`.

## Test Evidence
From `docs/sdlc/EPMCDMETST-78847/test-report.md` (second pass, `./mvnw clean verify`, JDK 21.0.13, BUILD SUCCESS):
- Backend: 59 tests, 0 failures, 0 errors (baseline 29 / 0 failures). 0 new failures vs baseline.
- Coverage (JaCoCo): lines 98.46% (128/130), branches 100% (10/10), instructions 99.42%. Gate 85% met. The 2 missed lines are the baseline `EcomProjectApplication.main`.
- Acceptance criteria: 7/7 verified by passing backend tests.
- First pass (commit f8e4557) was FAIL: 52 tests passed but line coverage was 83.08% (108/130).
- Front end: not touched, not re-run in the second pass; baseline is 22 tests with 2 failing and 6 lint errors (pre-existing, see below).

## Known Limitations
- **M-1**: `server.error.include-message` is not set, so the JSON `message` of error responses is empty. This differs from what `CLAUDE.md` says. No code change made here.
- **M-2**: `GET /api/products/category` with no id now returns `400` instead of `404`. Deliberate and pinned by a test.
- **D-5 follow-up**: no route renders `ProductDetail.jsx`; a new Jira story is needed to wire it up. Not created by this PR.
- **Coverage gate**: the first test run FAILED the gate at 83.08% (threshold 85%). It was fixed by user-approved, accessor-level `Product`/`Category` entity tests (d4a5b01). These raise the metric more than they reduce risk; the new endpoint code itself was already fully covered.
- `ProductControllerIT` is stale (asserts the pre-pagination flat array, calls `deleteAll()`) and is skipped by Surefire (`*IT` suffix, no Failsafe). It is not evidence for any AC.
- `jacoco-maven-plugin` in `pom.xml` has no version (pre-existing Maven warning).
- JDK 21 is required to build the backend.
- Pre-existing front-end failures, untouched: 2 vitest failures in `productsApi.test.js` (`vi is not defined`) and 6 ESLint errors.
- `docs/KNOWN-ISSUES.md` does not exist; issue ids in the test report are local to that report.
- No Gherkin or E2E artifacts exist for this Story; ACs are verified by backend tests only.
- `+1` and `007` ids are accepted as valid longs (documented, D-2).

## Reviewer Checklist
- [ ] `GET /api/products/{id}` returns 200 / 404 / 400 as described
- [ ] 404 body does not leak stack traces or class names
- [ ] `category/{id}` and other existing routes still work
- [ ] Entity tests in `ProductCategoryEntityTest` are acceptable as coverage-gap closure
- [ ] Known Limitations (M-1, M-2, D-5 follow-up) accepted or ticketed
- [ ] README and CHANGELOG accurate
- [ ] No secrets, `node_modules/` or `target/` committed

🤖 Generated with [Claude Code](https://claude.com/claude-code)
