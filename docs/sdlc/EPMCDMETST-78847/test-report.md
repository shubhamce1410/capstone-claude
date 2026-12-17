# Test Report - EPMCDMETST-78847

> Step 7. Re-run (second pass) independently by the tester agent on commit d4a5b01 (`mvnw.cmd clean verify`, JDK 21). The first pass (commit f8e4557, code at 6332fe7) was FAIL on line coverage; see section 9 for the history. Current verdict: PASS.

## 1. Environment

| Item | Value |
|---|---|
| Commit SHA (code under test) | d4a5b01 (first pass: 6332fe7) |
| Branch | `feature/EPMCDMETST-78847` |
| Java / Maven | JDK 21.0.13 (Eclipse Adoptium, shell-session only) / Maven wrapper, Spring Boot 3.4.4, JaCoCo 0.8.16 |
| Node / npm | not used (front end not touched, see 2) |
| Database | H2 in-memory, seeded by `DataSeeder` |

## 2. Test execution results

| Suite | Command | Passed | Failed | Skipped |
|---|---|---|---|---|
| Backend unit + integration | `./mvnw clean verify` (ecom-project) | 59 | 0 | 0 |
| Front-end unit | not run (story is backend-only; ecom-front unchanged) | n/a | n/a | n/a |
| Front-end e2e | not run (no API-level Playwright spec added) | n/a | n/a | n/a |

Backend per class: EcomProjectApplicationTests 1, DataSeederTest 2, ProductDetailErrorBodyTest 6, ProductDetailSeededIntegrationTest 1, ProductDetailTest 14, ProductPaginationSeededIntegrationTest 4, ProductPaginationTest 16, PagedResponseTest 2, ProductCategoryEntityTest 7 (added in d4a5b01), ProductServiceTest 6 (total 59). BUILD SUCCESS.

Not covered by the 59: `ProductControllerIT` is not executed by Surefire (`*IT` suffix, no Failsafe). It asserts against a flat array (the pre-pagination shape) and calls `deleteAll()`. It is stale and was not run; it is not evidence for any AC.

No Gherkin file or front-end E2E spec was generated: the Story changes only the backend and ecom-front is unchanged. This is a deviation from the Step 7 generation list and is recorded here.

## 3. Coverage

`pipeline-config.md` only states "Test Coverage Threshold: 85%" and does not name a metric. The report template and Step 7 name line and branch coverage; line coverage is used as the gate metric because it is the one the implementation notes and baseline have tracked.

### 3.1 Module-wide (from `target/site/jacoco/jacoco.csv`)

| Metric | Covered | Missed | % |
|---|---|---|---|
| Line | 128 | 2 | 98.46% (128/130) (first pass: 83.08%, 108/130) |
| Branch | 10 | 0 | 100% (10/10) |
| Instruction | 851 | 5 | 99.42% (851/856) (first pass: 93.8%, 803/856) |

Note: the instruction figure recomputed from jacoco.csv is 851/856; the 779/784 quoted in implementation-notes.md does not match the CSV (lines and branches do match). Immaterial to the gate.

### 3.2 Classes

| Class | Line | Branch |
|---|---|---|
| ProductService | 6/6 (100%) | n/a |
| ProductController | 14/14 (100%) | 8/8 (100%) |
| CategoryService 2/2, CategoryController 2/2, DataSeeder 52/52, PagedResponse 7/7 | 100% | 2/2 (DataSeeder) |
| Product (baseline, untouched; now covered by ProductCategoryEntityTest) | 28/28 (100%) (first pass 18/28) | n/a |
| model.Category (same) | 16/16 (100%) (first pass 6/16) | n/a |
| EcomProjectApplication (baseline, untouched) | 1/3 (33.3%) | n/a |

### 3.3 The 85% gate

**Met on line coverage: 98.46% >= 85%** (also branch 100%, instruction 99.42%). Production code, pom.xml, JaCoCo configuration and the threshold are unchanged since f8e4557 (verified with git diff: only the new test file and implementation-notes.md changed).

### 3.4 Uncovered code

2 missed lines remain, both baseline: the `main` method body of `EcomProjectApplication`.

### 3.5 Quality of the coverage-closing tests

`ProductCategoryEntityTest` (7 tests) was reviewed. It asserts real values: all-args constructors populate every field (checked individually, `assertSame` for references), default constructors yield null/0, setters round-trip and overwrite (including null and 0), and the Product-Category association links both ways. These are genuine behaviour checks with no vacuous assertions, but they are accessor-level tests of plain data classes; they raise the metric more than they reduce risk and would not catch logic regressions. Judged acceptable and not padding, with that caveat.

## 4. Baseline comparison

| | Baseline | Now | New failures |
|---|---|---|---|
| Backend tests | 29 / 0 fail | 59 / 0 fail | 0 |
| Backend line coverage | 82.7% (105/127) | 98.46% (128/130) | gate met (was 83.08% in first pass) |
| Front end | 22 tests, 2 failing (`productsApi.test.js`: `vi is not defined`), 6 lint errors | unchanged, not re-run | 0 (not touched) |

Known issues (pre-existing, not regressions): KI-A front-end `productsApi.test.js` 2 failures (`vi` not imported); KI-B 6 ESLint errors (`playwright.config.js` `process`, unused logos in `App.jsx`, `vi` in the test file); KI-C backend line coverage below 85% at baseline (82.7%), resolved by d4a5b01. Note: `docs/KNOWN-ISSUES.md` does not exist, so these ids are local to this report.

## 5. Acceptance criterion verification

| AC | Scenario | Evidence (test class.method) | Result |
|---|---|---|---|
| AC-1 | Existing id returns 200 with id, name, description, price | ProductDetailTest.existingIdReturns200WithFieldsUsedByFrontEnd; ProductDetailSeededIntegrationTest.everySeededProductIsRetrievableWithFrontEndFields | PASS |
| AC-2 | Unknown id 999999 returns 404 with standard error JSON | ProductDetailTest.unknownIdReturns404; ProductDetailErrorBodyTest.unknownIdIs404 | PASS |
| AC-3 | `abc` returns 400 with standard error JSON | ProductDetailTest.nonNumericIdReturns400, decimalIdReturns400; ProductDetailErrorBodyTest.nonNumericIdIs400, decimalIdIs400 | PASS |
| AC-4 | ids 0 and -1 return 404 | ProductDetailTest.zeroIdReturns404, negativeIdReturns404; ProductDetailErrorBodyTest.zeroIdIs404, negativeIdIs404 | PASS |
| AC-5 | Long overflow id returns 400 | ProductDetailTest.longOverflowIdReturns400; ProductDetailErrorBodyTest.overflowIdIs400 | PASS |
| AC-6 | 200 body has imageUrl, name, description, price, category.name | ProductDetailTest.existingIdReturns200WithFieldsUsedByFrontEnd; ProductDetailSeededIntegrationTest (all seeded products) | PASS |
| AC-7 | Existing list, category filter, categories unchanged | ProductDetailTest.listEndpointStillPaged, categoryPathNotCapturedByIdMapping, categoriesEndpointStillWorks, categoryWithNonNumericIdReturns400, categoryWithoutIdIsPinnedAs400; ProductPaginationTest (16); ProductPaginationSeededIntegrationTest (4); ProductServiceTest.getProductByCategoryDelegates | PASS |

AC coverage: 7/7 verified by passing backend tests (mapping unchanged and still valid in the second pass; the 7 new tests are not AC evidence). No Gherkin scenarios or E2E tests exist for them (see 2). Extra edge tests: plusPrefixedIdParsesAsLong, leadingZerosIdParsesAsLong.

## 6. Document quality check

| Document | Present | Errors |
|---|---|---|
| requirements.md | yes | none |
| architecture.md | yes | none |
| design-review.md | yes | none |
| implementation-plan.md | yes | none |
| implementation-notes.md | yes | earlier sections state 51 tests (history); fix-mode section states 59 tests; its instruction figure 779/784 differs from the CSV (851/856), minor |
| code-review.md | yes | none |
| test-report.md | yes (this file) | n/a |
| EPMCDMETST-78847.feature | no | not generated; backend-only story (deviation, see 2) |

Every AC has a mapped passing test. Other issue: `ProductControllerIT` is stale (see 2).

## 7. Defects

| Id | Severity | Description | Status |
|---|---|---|---|
| D-1 | High (gate) | Line coverage was 83.08%, below the 85% threshold (NFR-3). Fixed by user-approved test-only entity tests (d4a5b01); now 98.46% (128/130), verified independently. | Resolved |
| D-2 | Low | `ProductControllerIT` is stale (flat-array assertions, `deleteAll()`) and silently excluded from Surefire. | Open, pre-existing |
| D-3 | Low | pom.xml has no version for jacoco-maven-plugin (build warning). | Open, pre-existing |
| D-4 | Info | No Gherkin/E2E artifacts generated. | Accepted deviation |

## 8. Verdict

**PASS.** 59/59 backend tests pass (0 failures, 0 errors), 0 new failures versus baseline, 7/7 ACs verified, line coverage 98.46% (128/130), branch 100% (10/10), above the 85% gate. Open items D-2, D-3, D-4 are low/info and do not block. The front end was not touched and not re-run.

## 9. History and re-verification

- First pass (commit f8e4557, code at 6332fe7): FAIL. 52 tests passed but line coverage was 83.08% (108/130), below 85%. Options were put to the user.
- User ruled option 1 (meaningful tests for baseline entities, test-only). developer-agent added `ProductCategoryEntityTest` (7 tests) in d4a5b01; pushed 541e271..d4a5b01.
- Second pass (this run): independent `./mvnw clean verify` on JDK 21.0.13: 59 tests, 0 failures, BUILD SUCCESS; jacoco.csv gives lines 128/130, branches 10/10, instructions 851/856. `git diff d4a5b01^..d4a5b01` touches only `ProductCategoryEntityTest.java` (+108) and `implementation-notes.md` (+6). Since f8e4557 nothing changed in `ecom-project/pom.xml` or `src/main`, and no existing test file was modified or deleted.
