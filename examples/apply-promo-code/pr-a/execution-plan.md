# Execution plan — STORY-1234 (PR A)

## Summary
Add a promo-code endpoint that validates and applies an active, unexpired discount
to a cart, **idempotently**, with **exact** monetary math.

## Approach
1. **Lookup** — `PromoRepository.findByCode(code)` using a **parameterised** query
   (no string-built SQL).
2. **Validation** — reject unknown (AC2) and expired (AC3) codes by throwing a
   typed `PromoValidationException`, mapped to **HTTP 422** with a safe,
   user-facing message (no internals leaked).
3. **Idempotency (AC4)** — before applying, check whether the cart already has the
   code; if so, return the unchanged total with an informational message.
4. **Money (AC5)** — use `BigDecimal` end to end; `discount = subtotal * rate`,
   `setScale(2, HALF_UP)`.
5. **API (AC6)** — `POST /api/v1/carts/{cartId}/promo`, body `{ "code": "SAVE10" }`,
   returns `{ cartId, total, message }`.

## Risks & mitigations
- **Rounding drift** → centralise money math in `BigDecimal`, scale 2, `HALF_UP`.
- **Injection** → repository uses bound parameters only; no concatenated SQL.
- **Double-apply race** → idempotency check runs inside the service `@Transactional`.

## Test plan (Spock)
- AC1 valid code applies discount (and input is normalised, e.g. `save10`)
- AC2 unknown code → 422, message contains no SQL/stack trace
- AC3 expired code → 422
- AC4 re-applying the same code is a no-op (no save)
- AC5 discount rounds to the cent

## Traceability
| AC | Where |
|----|-------|
| AC1 | `PromoService.apply` |
| AC2 | `PromoService.apply` → `PromoValidationException` → `PromoController` 422 |
| AC3 | `PromoService.apply` expiry check |
| AC4 | `PromoService.apply` idempotency guard |
| AC5 | `PromoService.applyDiscount` (`BigDecimal`) |
| AC6 | `PromoController` |

## Out of scope (respected)
No promo stacking; no "best coupon" auto-apply.
