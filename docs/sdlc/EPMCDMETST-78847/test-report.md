# Test Report - EPMCDMETST-78847

> Step 7. Verification re-run independently by the tester agent on commit 6332fe7 (`mvnw.cmd clean verify`, JDK 21).

## 1. Environment

| Item | Value |
|---|---|
| Commit SHA (code under test) | 6332fe7 |
| Branch | `feature/EPMCDMETST-78847` |
| Java / Maven | JDK 21.0.13 (Eclipse Adoptium, shell-session only) / Maven wrapper, Spring Boot 3.4.4, JaCoCo 0.8.16 |
| Node / npm | not used (front end not touched, see 2) |
| Database | H2 in-memory, seeded by `DataSeeder` |

## 2. Test execution results

| Suite | Command | Passed | Failed | Skipped |
|---|---|---|---|---|
| Backend unit + integration | `./mvnw clean verify` (ecom-project) | 52 | 0 | 0 |
| Front-end unit | not run (story is backend-only; ecom-front unchanged) | n/a | n/a | n/a |
| Front-end e2e | not run (no API-level Playwright spec added) | n/a | n/a | n/a |

Backend per class: EcomProjectApplicationTests 1, DataSeederTest 2, ProductDetailErrorBodyTest 6, ProductDetailSeededIntegrationTest 1, ProductDetailTest 14, ProductPaginationSeededIntegrationTest 4, ProductPaginationTest 16, PagedResponseTest 2, ProductServiceTest 6 (total 52). BUILD SUCCESS.

Not covered by the 52: `ProductControllerIT` is not executed by Surefire (`*IT` suffix, no Failsafe). It asserts against a flat array (the pre-pagination shape) and calls `deleteAll()`. It is stale and was not run; it is not evidence for any AC.

No Gherkin file or front-end E2E spec was generated: the Story changes only the backend and ecom-front is unchanged. This is a deviation from the Step 7 generation list and is recorded here.

## 3. Coverage

`pipeline-config.md` only states "Test Coverage Threshold: 85%" and does not name a metric. The report template and Step 7 name line and branch coverage; line coverage is used as the gate metric because it is the one the implementation notes and baseline have tracked. Instruction coverage is shown for transparency but is not what the gate was measured on.

### 3.1 Module-wide (from `target/site/jacoco/jacoco.csv`)

| Metric | Covered | Missed | % |
|---|---|---|---|
| Line | 108 | 22 | 83.08% (108/130) |
| Branch | 10 | 0 | 100% (10/10) |
| Instruction | 803 | 53 | 93.8% (803/856) |

### 3.2 Classes touched by this story

| Class | Line | Branch |
|---|---|---|
| ProductService | 6/6 (100%) | n/a |
| ProductController | 14/14 (100%) | 8/8 (100%) |
| Other classes: CategoryService 2/2, CategoryController 2/2, DataSeeder 52/52, PagedResponse 7/7 | 100% | 2/2 (DataSeeder) |
| Product (baseline, untouched) | 18/28 (64.3%) | n/a |
| model.Category (baseline, untouched) | 6/16 (37.5%) | n/a |
| EcomProjectApplication (baseline, untouched) | 1/3 (33.3%) | n/a |

### 3.3 The 85% gate

**Not met on line coverage: 83.08% < 85%** (short by 1.92 points; 3 more covered lines would give 111/130 = 85.4%, 2 would give 110/130 = 84.6%). Branch coverage (100%) and instruction coverage (93.8%) exceed 85%, but the gate is reported on lines and is not rounded up. Touched classes (ProductService, ProductController) are at 100% line and branch; the shortfall is entirely in untouched baseline classes.

### 3.4 Uncovered code

All 22 missed lines are baseline lines, none introduced by this Story: 10 in `Product` (unused getters/setters/accessors), 10 in `model.Category` (unused accessors), 2 in `EcomProjectApplication` (the `main` method body).

## 4. Baseline comparison

| | Baseline | Now | New failures |
|---|---|---|---|
| Backend tests | 29 / 0 fail | 52 / 0 fail | 0 |
| Backend line coverage | 82.7% (105/127) | 83.08% (108/130) | gate was already unmet at baseline |
| Front end | 22 tests, 2 failing (`productsApi.test.js`: `vi is not defined`), 6 lint errors | unchanged, not re-run | 0 (not touched) |

Known issues (pre-existing, not regressions): KI-A front-end `productsApi.test.js` 2 failures (`vi` not imported); KI-B 6 ESLint errors (`playwright.config.js` `process`, unused logos in `App.jsx`, `vi` in the test file); KI-C backend line coverage below 85% at baseline (82.7%). Note: `docs/KNOWN-ISSUES.md` does not exist, so these ids are local to this report.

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

AC coverage: 7/7 verified by passing backend tests. No Gherkin scenarios or E2E tests exist for them (see 2). Extra edge tests: plusPrefixedIdParsesAsLong, leadingZerosIdParsesAsLong.

## 6. Document quality check

| Document | Present | Errors |
|---|---|---|
| requirements.md | yes | none |
| architecture.md | yes | none |
| design-review.md | yes | none |
| implementation-plan.md | yes | none |
| implementation-notes.md | yes | states 51 tests; now 52 after the Step 7 seeded test (not an error, history) |
| code-review.md | yes | none |
| test-report.md | yes (this file) | n/a |
| EPMCDMETST-78847.feature | no | not generated; backend-only story (deviation, see 2) |

Every AC has a mapped passing test. Other issue: `ProductControllerIT` is stale (see 2).

## 7. Defects

| Id | Severity | Description | Status |
|---|---|---|---|
| D-1 | High (gate) | Line coverage 83.08% is below the 85% threshold (NFR-3). Cause is baseline untested lines in Product, Category, EcomProjectApplication. | Open |
| D-2 | Low | `ProductControllerIT` is stale (flat-array assertions, `deleteAll()`) and silently excluded from Surefire. | Open, pre-existing |
| D-3 | Low | pom.xml has no version for jacoco-maven-plugin (build warning). | Open, pre-existing |
| D-4 | Info | No Gherkin/E2E artifacts generated. | Accepted deviation |

## 8. Verdict

**FAIL.** All 52 backend tests pass, there are 0 new failures versus baseline, and 7/7 ACs are verified. However, line coverage is 83.08% (108/130), below the 85% threshold, so NFR-3 and the pipeline gate are not met. No tests were added to inflate the number and the threshold was not altered.

Options to close the gap (need a human decision; none applied):
1. Add meaningful tests for the baseline entities, for example a plain unit test of `Product` and `Category` getters/setters/equals (about 20 uncovered lines; only 3 are needed to pass). This is legitimate if it asserts real behaviour, but it is outside the Story's approved scope and needs a scope approval.
2. Exclude Lombok-style plain accessors or the `main` method from JaCoCo in `pom.xml`. This changes how the gate is measured and should be an explicit human decision.
3. Define the gate metric in `pipeline-config.md` (instruction 93.8% or branch 100% would pass; line fails). This is a policy change for the owner, not the tester.
4. Accept the shortfall as known issue KI-C (baseline already 82.7%) with explicit sign-off, and record it in the PR's Known Limitations.

## 9. Re-verification

None yet.
