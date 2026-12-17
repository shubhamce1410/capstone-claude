# Implementation Notes - EPMCDMETST-78847

## Baseline (before changes)

Branch: feature/EPMCDMETST-78847. No production code or tests modified. Run date 2026-12-17.

### Backend (ecom-project, `mvnw.cmd clean verify`) - BASELINE NOT OBTAINED (environment blocker)

| Attempt | JDK | Result |
|---|---|---|
| 1 | Microsoft OpenJDK 17.0.21 (default JAVA_HOME) | BUILD FAILURE at compile: `release version 21 not supported` |
| 2 | OpenJDK 26.0.1 (`~/.jdks/openjdk-26.0.1`, JAVA_HOME overridden for the shell only) | BUILD FAILURE at compile: `ExceptionInInitializerError: com.sun.tools.javac.code.TypeTag :: UNKNOWN` (Lombok 1.18.36 incompatible with JDK 26 javac) |

- Tests run / failed / errored: 0 / 0 / 0 (no test phase reached; compilation failed).
- JaCoCo: not produced (no tests executed).
- Pre-existing test failures: unknown for the backend. Needed: a JDK 21 (project targets Java 21); only JDK 17 and 26 are installed.
- pom.xml also warns: `build.plugins.plugin.version for org.jacoco:jacoco-maven-plugin is missing`.
- `docs/KNOWN-ISSUES.md` does not exist in the repo, so KI-1..KI-3 could not be consulted.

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
- `npm run build`, `npm run test:e2e`: not run (backend cannot start).

(Remaining sections - tasks, files, results, deviations - to be completed after implementation.)
