# Requirements Specification
- **User Story**: EPMCDMETST-78847 - As a shopper, I can view a product details page so that I can see full information before purchasing.
  Scope: add backend endpoint `GET /api/products/{id}` returning a single Product JSON; 404 when the id does not exist; 400 when the id is malformed. Must stay compatible with the existing call in `ProductDetail.jsx`.

## Current State (read-only findings)
- `ProductController` (`/api/products`) exposes only the paged list and `category/{categoryId}`. There is no `/{id}` handler, although `CLAUDE.md` lists one. `ProductService` has no find-by-id method.
- `ProductDetail.jsx` already calls `http://localhost:8080/api/products/${id}`.
- `docs/KNOWN-ISSUES.md`: Not Found.

## Clarifications
| # | Question | Answer (approved) | Effect on requirements |
|---|----------|-------------------|------------------------|
| 1 | How are numeric-but-unusual ids (0, negatives, overflow) handled? | Any value that parses as a Long (including 0 and negatives) is looked up and returns 404 if absent. Anything that does not parse as a Long, including overflow, returns 400. No "id must be positive" rule. | FR-3, FR-4 |
| 2 | Error body format? | Spring's standard error JSON (status, error, message, path) for 404 and 400; no custom error DTO; message must not leak internals. | FR-5, NFR-2 |

Approved assumptions:
- The 200 response is the existing Product JSON including nested category; no new DTO.
- Backend-only change; `ProductDetail.jsx` is not modified and must keep working (fields `imageUrl`, `name`, `description`, `price`, `category.name` unchanged).
- CORS stays as is on the controller (`http://localhost:5173`).
- A missing `/products/:id` front-end route, if any, is out of scope.

## Functional Requirements
- **FR-1**: `GET /api/products/{id}` shall exist and return a single Product JSON object (not a list or paged wrapper).
- **FR-2**: When a product with the given id exists, respond 200 with the product's `id`, `name`, `description`, `price`, and the existing nested `category` and `imageUrl` fields.
- **FR-3**: When `{id}` parses as a Long but no product has that id (including 0, negatives, and 999999), respond 404.
- **FR-4**: When `{id}` does not parse as a Long (for example `abc`, decimals, or values overflowing Long), respond 400.
- **FR-5**: 404 and 400 responses shall use Spring's standard error JSON (status, error, message, path); no custom error DTO.
- **FR-6**: Existing endpoints (`GET /api/products` paged list, `/api/products/category/{categoryId}`, `/api/categories`) shall keep their behaviour; `/api/products/category/...` must not be captured by `/{id}`.

## Non-Functional Requirements
- **NFR-1 (Compatibility)**: Response field names and types stay unchanged so `ProductDetail.jsx` works without modification. CORS configuration is unchanged.
- **NFR-2 (Security)**: Error messages shall not expose stack traces, class names, or other internals.
- **NFR-3 (Quality)**: New code is covered by automated tests; overall coverage meets the 85% threshold in `pipeline-config.md` (enforced by tester agent).
- **NFR-4 (Scope)**: No new dependencies and no front-end changes.

## Acceptance Criteria
- **AC-1**: Given a product exists with id `<id>`, GET `/api/products/<id>` returns 200 and a body containing that `id`, plus `name`, `description` and `price`.
- **AC-2**: Given no product with id 999999, GET `/api/products/999999` returns 404 with Spring's standard error JSON.
- **AC-3**: GET `/api/products/abc` returns 400 with Spring's standard error JSON.
- **AC-4**: GET `/api/products/0` and `/api/products/-1` return 404 (unless a product exists with that id).
- **AC-5**: GET `/api/products/99999999999999999999` (Long overflow) returns 400.
- **AC-6**: The 200 body contains `imageUrl`, `name`, `description`, `price`, and `category.name`, as consumed by `ProductDetail.jsx`.
- **AC-7**: Existing list, category-filter and categories endpoints behave as before.

## Open Questions
- None blocking. Note: `CLAUDE.md` API section already lists `/api/products/{id}` although the code lacks it; consider correcting docs after implementation.
