# Architecture & Design - EPMCDMETST-78847 (Product detail endpoint)

## 1. Architecture Recommendation
Add one backend read endpoint, `GET /api/products/{id}`, implemented in the existing Spring layers (controller -> service -> repository) using `JpaRepository.findById`. **Logic lives in the backend**: looking up a single record by key is a data-access concern, and the front end (`ProductDetail.jsx`) already fetches this URL. Filtering/sorting in `App.jsx` is unrelated and is not touched. No front-end, dependency, entity, or CORS change (NFR-1, NFR-4).

Rejected: fetching the full list and finding the product in the browser (O(n), breaks with paging, does not satisfy FR-1).

## 2. Component Diagram (High-Level)
```
Browser (React, :5173)
  ProductDetail.jsx --fetch GET /api/products/{id}-->
Spring Boot (:8080)
  ProductController.getProductById(Long id)
        |  productService.getProductById(id)
  ProductService  --> Optional<Product>
        |  productRepository.findById(id)
  ProductRepository (JpaRepository<Product,Long>) --> H2 (in-memory)
  Errors: ResponseStatusException(404) / Spring type-mismatch (400)
        -> Spring BasicErrorController -> standard error JSON
```

## 3. EPMCDMETST-78847 Components & Responsibilities
| Layer | Component | Change | Responsibility |
|---|---|---|---|
| Controller | `ProductController` | add `@GetMapping("/{id}")` | Bind `Long id`, call service, map empty result to 404 |
| Service | `ProductService` | add `getProductById(Long)` returning `Optional<Product>` | Delegate to repository; keep controller free of persistence |
| Repository | `ProductRepository` | none | Inherited `findById` |
| Model | `Product`, `Category` | none | Existing JSON shape reused (no DTO) |
| Front end | `ProductDetail.jsx` | none | Already handles 200 / 404 / other errors |

## 4. Technology Choices
- `@PathVariable Long id` with Spring's built-in conversion: any non-Long (`abc`, `1.5`, overflow `99999999999999999999`) raises a type-mismatch, which Spring maps to **400** automatically (FR-4, AC-3, AC-5). Same behaviour the existing `category/{categoryId}` already has. Rejected: taking `String` and parsing manually (more code, same result); Bean Validation `@Positive` (contradicts clarification 1: 0 and negatives must return 404).
- `Optional` from the service + `ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found")` in the controller: consistent with the existing `ResponseStatusException` use in this controller. Rejected: custom exception + `@ControllerAdvice` / custom error DTO (explicitly out of scope, FR-5).
- Return the `Product` entity directly (assumption approved: no DTO).
- No new dependencies.

## 5. Data Flow
1. Browser requests `GET /api/products/42`.
2. Spring converts `42` to `Long`; on failure -> 400 error JSON, controller not invoked.
3. Controller calls `productService.getProductById(42)`.
4. Service calls `findById`; the `@ManyToOne` category is eager by default, so nested `category` serialises.
5. Present -> 200 + Product JSON. Absent -> `ResponseStatusException(404)` -> standard error JSON.

## 6. Low-Level Design
### Backend
- **Entity/Repository**: unchanged.
- **Service**:
  ```java
  public Optional<Product> getProductById(Long id){ return productRepository.findById(id); }
  ```
- **Controller**:
  ```java
  @GetMapping("/{id}")
  public Product getProductById(@PathVariable Long id){
      return productService.getProductById(id)
          .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
  }
  ```
- **Routing (FR-6)**: `/{id}` is a single path segment; `/category/{categoryId}` has two segments, and `/api/products` (list) has none, so no collision. Spring also prefers literal patterns over variables. The `category` literal alone (`/api/products/category`) would hit `/{id}` and return 400, which is acceptable (previously 404/no handler); noted in risks.
- **Validation**: type conversion only; no range rule (0/negatives look up and 404).
- **Errors**: 404 message is a fixed generic string with no ids, classes, or stack traces (NFR-2). Note `application.properties` does not set `server.error.include-message`; with Spring Boot defaults the `message` field is empty in the error JSON, and `server.error.include-stacktrace` defaults to `never`. If the `message` text is to be asserted in tests, the test must set the property explicitly; do not change the main config to make it so.

### Frontend
No changes. State, API calls and `data-testid`s are unchanged. 404 -> "Product not found" view; 400/other -> error view with Retry (existing behaviour). Rendering depends on `imageUrl`, `name`, `description`, `price`, `category.name`, all present in the serialised entity.

## 7. API Contract
`GET /api/products/{id}`

| Case | Status | Body |
|---|---|---|
| Exists | 200 | `{ "id", "name", "description", "imageUrl", "price", "category": { "id", "name", ... } }` (existing Product shape) |
| Parses as Long, absent (incl. 0, -1, 999999) | 404 | Spring standard error JSON (`timestamp,status,error,message,path`) |
| Not a Long (`abc`, `1.5`, overflow) | 400 | Spring standard error JSON |

Existing endpoints unchanged; additive and backward compatible.

## 8. Wireframes
Not applicable (no UI change). Existing page:
```
+------------------------------+
| Product Details              |
| [image]                      |
| Name / description / $price  |
| Category: <name>             |
| [Back to catalog]            |
+------------------------------+
```

## 9. Error Handling
- 404 and 400 as in section 7; client already distinguishes 404 from other failures.
- Unexpected exceptions fall to Spring's default 500 JSON (no stack trace by default).

## 10. Risks
| Risk | Mitigation |
|---|---|
| Error `message` is empty by default, so "message" tests may fail | Assert status/error/path; set property in test only if message is asserted |
| `GET /api/products/category` (no id) now returns 400 rather than 404 | Minor, documented; no requirement covers it |
| Entity serialised directly (lazy/serialization changes later) | Category is eager `@ManyToOne` today; test AC-6 guards the shape |
| `CLAUDE.md` lists this endpoint, and requirements suggest correcting docs | `CLAUDE.md` is left untouched in this story (D-6); the endpoint becomes accurate once implemented. Any further doc correction is a separate change |
| `server.error.include-message=always` mentioned in `CLAUDE.md` is absent from `application.properties` | Not changed here; recorded under Known Limitations (section 13) |

## 11. Test Approach (for stages 4/7)
Reuse the existing test style (`ProductControllerIT`, `ProductPaginationTest`) and seeded data (D-7).
- Service unit test (Mockito): found / empty.
- MockMvc controller/integration tests: seeded-id 200 asserting the AC-6 fields, including `category.name` (AC-1, AC-6, D-7); 404 for 999999, 0, -1 (AC-2, AC-4); 400 for `abc`, `1.5`, overflow (AC-3, AC-5). Error-body assertions check `status`, `error` and `path` only (D-1).
- Optional test documenting that `+1` and `007` parse as Long and resolve to id 1 with 200 (D-2).
- Regression (AC-7): list, `category/{id}`, `/api/categories`, `category/abc` (400), and `GET /api/products/category` (no id) pinned as 400 so the change from 404 is deliberate (D-3).
- Coverage: new service and controller lines must be covered for the 85% gate (tester agent reads JaCoCo).

## 11a. Implementation Notes
- Import `org.ecom.productcatalog.Product` (the entity is in the root package, not `model`); do not relocate it (D-4).
- Error `message`: "standard error JSON" means Spring's default body; `message` is present but may be empty without `server.error.include-message`. This is treated as compliant with FR-5; NFR-2 holds either way (D-1).
- `+1` and leading-zero ids (`007`) are valid Longs and return 200 for the matching id (D-2).

## 12. Traceability
| Requirement | Design element |
|---|---|
| FR-1, FR-2 | `@GetMapping("/{id}")` returning `Product` (sections 6, 7) |
| FR-3 | `Optional.empty` -> `ResponseStatusException(404)`; no range rule |
| FR-4 | `@PathVariable Long` type-mismatch -> 400 |
| FR-5 | Spring default error handling, no `@ControllerAdvice`/DTO |
| FR-6 | Distinct path segment counts; regression tests |
| NFR-1 | Entity JSON reused; CORS annotation untouched; no front-end change |
| NFR-2 | Fixed generic 404 text; default stacktrace suppression |
| NFR-3 | Test approach (section 11) |
| NFR-4 | No dependencies, no front-end edits |
| AC-1..AC-7 | Sections 7 and 11 |

## 13. Known Limitations (carry into PR)
- `ProductDetail.jsx` exists but no route renders it (no `Route` / `products/:id`), so shoppers cannot reach the page yet. Out of scope; a follow-up Jira story for the front-end route is to be raised (D-5).
- `CLAUDE.md` says `server.error.include-message=always` is a local-dev setting, but it is not in `application.properties`; error `message` is empty by default. `CLAUDE.md` not changed in this story (D-6).
- `GET /api/products/category` (no id) now returns 400 instead of 404.

## 14. Changes after design review
| Decision | What changed | Where |
|---|---|---|
| D-1 | Clarified empty `message` is FR-5 compliant; tests assert `status`, `error`, `path` only | Sections 11, 11a |
| D-2 | Documented `+1`/`007` acceptance; optional test | Sections 11, 11a |
| D-3 | Added regression test pinning `/api/products/category` as 400 plus `category/abc` | Section 11 |
| D-4 | Specified `org.ecom.productcatalog.Product` import, no relocation | Section 11a |
| D-5 | Follow-up story for missing route listed under Known Limitations | Section 13 |
| D-6 | Reconciled risk-table rows with requirements; `CLAUDE.md` untouched; discrepancy recorded | Sections 10, 13 |
| D-7 | Test approach follows existing conventions, seeded 200 test for AC-6 | Section 11 |
