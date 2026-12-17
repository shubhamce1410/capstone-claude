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

(Remaining sections - tasks, files, results, deviations - to be completed after implementation.)
