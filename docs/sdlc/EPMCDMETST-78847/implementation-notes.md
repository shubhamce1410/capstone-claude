# Implementation Notes - EPMCDMETST-78847

## Baseline (before changes)

Branch: feature/EPMCDMETST-78847. No production code or tests modified. Run date 2026-12-17.

### Backend (ecom-project, `mvnw.cmd clean verify`) - BASELINE OBTAINED

**Builds must use JDK 21** (project targets Java 21; JDK 17 fails with `release version 21 not supported`, JDK 26 fails because Lombok 1.18.36 is incompatible with its javac). Baseline run with Eclipse Adoptium JDK 21.0.13 (`C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot`), JAVA_HOME and PATH set for the shell session only.

- Result: BUILD SUCCESS.
- Tests run / failed / errored / skipped: **29 / 0 / 0 / 0**.
  - DataSeederTest 2, ProductPaginationSeededIntegrationTest 4, ProductPaginationTest 16, PagedResponseTest 2, EcomProjectApplicationTests 1, ProductServiceTest 4.
- Pre-existing backend failures: none.
- JaCoCo (`target/site/jacoco/jacoco.csv`, totals): instructions 784/837 = 93.7%, branches 10/10 = 100%, lines 105/127 = 82.7%.
  - Lines missed: `org.ecom.productcatalog.Product` 10 (of 28), `model.Category` 10 (of 16), `EcomProjectApplication` 2 (of 3). All other classes 100% line coverage. Note the line figure is below the 85% gate in `pipeline-config.md` at baseline.
- App start (`mvnw spring-boot:run`, :8080): starts; `GET /api/products` returns 200 JSON (paged shape `{"items":[...]}`), `GET /api/categories` returns 200. Process stopped afterwards (port closed).
- pom.xml warns: `build.plugins.plugin.version for org.jacoco:jacoco-maven-plugin is missing`.
- `docs/KNOWN-ISSUES.md` does not exist in the repo, so KI-1..KI-3 could not be consulted.
- Supersedes the earlier attempt (commit 6a4bf84) that failed to compile on JDK 17/26.

### Front end (ecom-front/ecom-catalog-react) - run (cheap)

- `npm install`: ok.
- `npm test` (vitest): 3 files (1 failed, 2 passed); 22 tests: 20 passed, 2 failed.
  - Failing: `src/api/productsApi.test.js > productsApi > fetchProducts sends query params and returns json`
  - Failing: `src/api/productsApi.test.js > productsApi > fetchCategories sends request to /api/categories`
  - Cause: `ReferenceError: vi is not defined` (test file does not import `vi` from vitest).
- `npm run lint`: 6 errors, 0 warnings:
  - `playwright.config.js` 8:14, 11:14, 13:10 `'process' is not defined`
  - `src/App.jsx` 2:8 `reactLogo` unused, 3:8 `viteLogo` unused
  - `src/api/productsApi.test.js` 9:24 `'vi' is not defined`
- `npm run build`, `npm run test:e2e`: not run in this baseline.

## Tasks

| Task | Status | Commit |
|---|---|---|
| T-1 `ProductService.getProductById` (returns `Optional<Product>` via `findById`) | done | 81ff4a9 |
| T-2 `GET /api/products/{id}` in `ProductController` (404 `ResponseStatusException` "Product not found") | done | 2c7b6e4 |
| T-3 Mockito unit tests for the service (found / not found) | done | 191da8f |
| T-4 Endpoint tests (200 + fields, 404 for 999999/0/-1, 400 for abc/1.5/overflow) | done, in new class `ProductDetailTest` | bab603f |
| T-5 Regression tests (list paged, `category/{id}`, `/api/categories`, `category/abc` 400, `category` no id 400) | done, in `ProductDetailTest` | bab603f |
| T-6 `+1` and `007` parse as Long, 200 | done, in `ProductDetailTest` | bab603f |
| T-7 `clean verify`, JaCoCo read, this notes file | done (coverage gate NOT met, see below) | this commit |

## Files changed (vs. baseline 46c3a12)

- `ecom-project/src/main/java/org/ecom/productcatalog/controller/ProductController.java` (+6)
- `ecom-project/src/main/java/org/ecom/productcatalog/service/ProductService.java` (+5)
- `ecom-project/src/test/java/org/ecom/productcatalog/service/ProductServiceTest.java` (+19)
- `ecom-project/src/test/java/org/ecom/productcatalog/controller/ProductDetailTest.java` (new, 14 tests)
- `ecom-project/src/test/java/org/ecom/productcatalog/controller/ProductDetailErrorBodyTest.java` (new, 6 tests)
- `docs/sdlc/EPMCDMETST-78847/implementation-notes.md`

No changes under `ecom-front/`, no `pom.xml` change, no `CLAUDE.md` change. No new dependencies were added (verified: `git diff 46c3a12..HEAD` shows no pom.xml change).
Import note (D-4): `Product` is imported as `org.ecom.productcatalog.Product`; the file was not moved.

## Results (independently re-run by the lead developer)

Command: `./mvnw clean verify` in `ecom-project/`, JDK 21.0.13.

- BUILD SUCCESS. Tests run 51, failures 0, errors 0, skipped 0 (baseline 29/0/0/0).
- New tests: ProductServiceTest +2 (6 total), ProductDetailTest 14, ProductDetailErrorBodyTest 6 = 22 new; 29 + 22 = 51.
- Regressions vs. baseline: 0 (all 29 baseline tests still pass).
- JaCoCo lines: 108 covered / 22 missed of 130 = 83.1% (baseline 82.7%). **Below the 85% gate in `pipeline-config.md`.**
  The new `ProductService.getProductById` and `ProductController.getProductById` lines are covered. The missed lines are the baseline ones in `Product`, `model.Category` and `EcomProjectApplication`. Not fixed in this step, and no coverage-only tests were added; left for Step 7 (tester agent).
- Build/package: `clean verify` includes package; success.
- App start (`mvnw spring-boot:run`, :8080), curl results:
  - `GET /api/products/1` -> 200, JSON with id, name, description, imageUrl, price, category.
  - `GET /api/products/999999` -> 404, `{"timestamp":...,"status":404,"error":"Not Found","path":"/api/products/999999"}`.
  - `GET /api/products/abc` -> 400, `{"status":400,"error":"Bad Request",...}`.
  - `GET /api/products` -> 200. App stopped afterwards (port closed).
- Front end: not touched; baseline FE results above unchanged by this story (not re-run).

## Deviations from the plan

1. T-4/T-5/T-6 tests were placed in NEW test classes (`ProductDetailTest`, `ProductDetailErrorBodyTest`) instead of `ProductControllerIT` as the plan listed. Plan allowed a new class for T-4 only if the existing one did not fit; this was a developer choice. (Note: Surefire skips `*IT.java`, so a new test in `ProductControllerIT` would not have run under `mvn test` anyway.)
2. MockMvc does not perform the `/error` dispatch, so it cannot see the JSON error body. Body assertions (`status`, `error`, `path`; no `message`, per D-1) live in `ProductDetailErrorBodyTest`, which runs against a real server. `ProductDetailTest` asserts status codes (and the response error message) only.
3. JaCoCo line coverage 83.1% is below the 85% gate; not remedied here (see Results).
4. `docs/KNOWN-ISSUES.md` does not exist, so KI-1..KI-3 could not be consulted.

## Known Limitations (for PR)

- D-5: no `/products/:id` front-end route exists; follow-up Jira story needed. Front end untouched (NFR-4).
- D-6: `server.error.include-message` is not set in the running app; error bodies contain no `message` field (observed above), so clients must rely on status code.
- `GET /api/products/category` (no id) now returns 400 because it matches `/{id}`.
- Ids `+1` and `007` parse as Long and return the product (D-2).

## Fix mode: coverage gate (test-report.md FAIL, 83.08% lines)

User-approved option 1 (test-only scope). Added `ecom-project/src/test/java/org/ecom/productcatalog/model/ProductCategoryEntityTest.java` (7 tests): constructor, default-constructor, setter round-trip/overwrite for Product and Category, and the Product-Category relationship. No production code, pom, JaCoCo or threshold changes.

Result of `./mvnw clean verify`: 59 tests, 0 failures, 0 errors, BUILD SUCCESS. JaCoCo lines 128/130 covered (98.46%, was 108/130 = 83.08%); branches 10/10 (100%); instructions 779/784 covered (99.4%). Product and Category now 28/28 and 16/16 lines. Remaining misses: 2 lines of EcomProjectApplication (main method bootstrap).
