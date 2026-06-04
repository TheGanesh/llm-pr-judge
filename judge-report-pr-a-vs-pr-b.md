# PR Judgment: PR-A vs PR-B

## Overall Result

**Winner: PR-A** (margin: 0.95)

PR-A comprehensively implements all 6 acceptance criteria with proper error handling, security (parameterised queries), exact monetary math (BigDecimal), and full test coverage. PR-B has critical security vulnerabilities (SQL injection), violates the spec (uses double instead of BigDecimal, wrong endpoint signature), adds out-of-scope features (auto-apply best coupon), and has no tests.

## Per-Group Scores

| Group | Weight | PR-A Score | PR-B Score | Winner |
|-------|--------|------------|------------|--------|
| Spec fidelity | 0.35 | 1.00 | 0.00 | PR-A |
| Markdown artifacts | 0.20 | 0.75 | 0.00 | PR-A |
| Code quality | 0.30 | 1.00 | 0.00 | PR-A |
| Consistency | 0.15 | 1.00 | 0.00 | PR-A |

## Top 3 Deciding Evidence

1. **Critical security vulnerability in PR-B:** SQL injection at `PromoService.java:17` uses string concatenation: `"SELECT rate FROM promo_code WHERE code = '" + code + "'"`. PR-A uses parameterised queries via repository at `PromoService.java:32`.

2. **PR-B violates spec scope:** Implements auto-apply best coupon feature at `execution-plan.md:6-7` and `PromoService.java:38-44`, which is explicitly out-of-scope per the spec. PR-A respects out-of-scope constraints at `execution-plan.md:37`.

3. **PR-B has no tests:** PR-A has 5 comprehensive test cases covering all ACs at `PromoServiceSpec.groovy:18-73`. PR-B has zero tests, violating the non-functional requirement for unit tests.

## Risks

- PR-B: SQL injection vulnerability at `PromoService.java:17` allows arbitrary code execution
- PR-B: No input validation allows null/blank codes to cause runtime errors
- PR-B: Uses double for monetary calculations violates AC5, causes rounding errors
- PR-B: No idempotency check allows duplicate promo applications
- PR-B: No expiry check allows expired codes to be applied
- PR-B: Wrong endpoint signature (`/promo/apply` vs `/api/v1/carts/{cartId}/promo`) violates AC6
- PR-B: No tests for any acceptance criteria
