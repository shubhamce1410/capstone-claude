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
| `CLAUDE.md` already lists this endpoint before it existed | Docs now accurate once implemented; no doc change needed |
| `server.error.include-message=always` mentioned in `CLAUDE.md` is absent from `application.properties` | Flagged to the team; not changed here |

## 11. Test Approach (for stages 4/7)
- Service unit test (Mockito): found / empty.
- `@WebMvcTest`/MockMvc controller tests: 200 with fields (AC-1, AC-6), 404 for 999999, 0, -1 (AC-2, AC-4), 400 for `abc`, `1.5`, overflow (AC-3, AC-5).
- Integration (`@SpringBootTest` + MockMvc) regression: list, `category/{id}`, `/api/categories` (AC-7).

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
