# STORY-1234: Apply a promo code to the shopping cart

## Context
Customers on the AT&T storefront want to redeem promotional codes (e.g. `SAVE10`)
to get a discount on their cart before checkout. Promo codes are managed by the
marketing team and stored in the `promo_code` table (`code`, `rate`, `valid_to`).

## User story
> **As a** signed-in customer
> **I want** to apply a promo code to my cart
> **So that** the eligible discount is reflected in my cart total.

## Acceptance criteria
- **AC1** — A valid, active promo code applies its discount to the cart total.
- **AC2** — An unknown promo code is rejected with a clear, user-safe error
  (no stack trace, no SQL, no internal details leaked to the client).
- **AC3** — An expired promo code (past `valid_to`) is rejected.
- **AC4** — A promo code can be applied **at most once** per cart; re-applying the
  same code is a no-op with an informational message (idempotent).
- **AC5** — Monetary amounts are **exact to the cent** (no floating-point rounding
  errors).
- **AC6** — The endpoint is `POST /api/v1/carts/{cartId}/promo` with body
  `{ "code": "SAVE10" }` and returns the updated cart total.

## Out of scope
- Stacking multiple **different** promo codes on one cart (future story).
- Auto-suggesting or auto-applying the "best" promo code for the customer.

## Non-functional
- Input MUST be validated; the API MUST be safe against injection.
- Unit tests are required for the discount logic and for **each** rejection path
  (unknown, expired, re-apply).
