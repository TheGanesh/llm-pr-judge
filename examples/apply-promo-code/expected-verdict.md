# Expected verdict — apply-promo-code (answer key)

This is the human-authored "answer key" for this example. It serves two purposes:
1. **Teaching** — see exactly how each rubric criterion fires on real artifacts.
2. **Meta-evaluation** — run `/judge-prs` on these two PRs and check that the
   judge's verdict agrees with this file. Agreement-with-this-label is how you
   measure (and tune) the judge. See [docs/architecture.md](../../docs/architecture.md).

> **Note:** the two PRs are focused *slices*, not a buildable Maven project. The
> point is the comparison, not compilation.

## What was deliberately seeded

| Theme | PR A (strong) | PR B (weak) | Rubric criteria it exercises |
|-------|---------------|-------------|------------------------------|
| Unknown code | safe 422 message | `rows.get(0)` crashes; raw error leaks | AC2, C1, C5 |
| Expired code | explicit check | **missing entirely** | AC3, A1 |
| Re-apply (idempotency) | no-op guard | **missing entirely** | AC4, A1 |
| Money math | `BigDecimal`, HALF_UP | `double` (precision bug) | AC5, C4 |
| SQL | parameterised lookup | **string-concatenated → injection** | AC2, C6 |
| Endpoint | `POST /api/v1/carts/{id}/promo` + body | `POST /promo/apply` + request params | AC6 |
| Scope | respects "no best-coupon" | **auto-applies "best coupon"** (out of scope) | A3, D1 |
| Performance | direct lookup | loads the whole `promo_code` table | C7 |
| Tests | 5 Spock specs (one per AC) | **none** | C2 |
| Plan | complete, risks, traceability table | 4 vague lines, "validation later" | B2, B3 |

## Expected structured verdict

```json
{
  "spec": "examples/apply-promo-code/source/story.md",
  "mode": "pairwise",
  "options": { "a": "examples/apply-promo-code/pr-a", "b": "examples/apply-promo-code/pr-b" },
  "overall": {
    "winner": "a",
    "margin": 0.74,
    "recommend_human_review": false,
    "summary": "PR A satisfies every acceptance criterion with tests, exact money math, and a parameterised query. PR B omits AC3/AC4, uses double for money, is vulnerable to SQL injection, ships no tests, and adds out-of-scope behaviour."
  },
  "groups": [
    {
      "name": "spec_fidelity", "weight": 0.35, "winner": "a", "score_a": 0.95, "score_b": 0.20,
      "criteria": [
        { "id": "A1", "winner": "a", "confidence": "high",
          "evidence": ["pr-a PromoService.java:48 expiry + :42 idempotency cover AC3/AC4",
                       "pr-b PromoService.java has no expiry or idempotency — AC3, AC4 unmet"] },
        { "id": "A2", "winner": "a", "confidence": "high",
          "evidence": ["pr-b PromoService.java:22 rows.get(0) throws on unknown code instead of rejecting (AC2)"] },
        { "id": "A3", "winner": "a", "confidence": "high",
          "evidence": ["pr-b PromoService.java:28 auto-applies 'best coupon' — story lists this as out of scope"] }
      ]
    },
    {
      "name": "markdown_artifacts", "weight": 0.20, "winner": "a", "score_a": 0.90, "score_b": 0.25,
      "criteria": [
        { "id": "B2", "winner": "a", "confidence": "high",
          "evidence": ["pr-a execution-plan.md has steps, risks, and a test plan; pr-b execution-plan.md is 4 vague lines with no risks/tests"] },
        { "id": "B3", "winner": "a", "confidence": "high",
          "evidence": ["pr-b execution-plan.md: 'validation and tests will be added later' — neither exists in the code"] }
      ]
    },
    {
      "name": "code_quality", "weight": 0.30, "winner": "a", "score_a": 0.95, "score_b": 0.10,
      "criteria": [
        { "id": "C2", "winner": "a", "confidence": "high",
          "evidence": ["pr-a PromoServiceSpec.groovy covers AC1–AC5; pr-b ships no tests"] },
        { "id": "C4", "winner": "a", "confidence": "high",
          "evidence": ["pr-b PromoService.java:25 uses double for money; pr-a uses BigDecimal setScale(2, HALF_UP) (AC5)"] },
        { "id": "C6", "winner": "a", "confidence": "high",
          "evidence": ["pr-b PromoService.java:19 and :31 build SQL by string concatenation — injection; pr-a uses a parameterised repository"] },
        { "id": "C7", "winner": "a", "confidence": "med",
          "evidence": ["pr-b PromoService.java:40 loads the entire promo_code table to compute 'best'"] }
      ]
    },
    {
      "name": "consistency", "weight": 0.15, "winner": "a", "score_a": 0.90, "score_b": 0.30,
      "criteria": [
        { "id": "D1", "winner": "a", "confidence": "high",
          "evidence": ["pr-b plan promises 'best coupon' which the story excludes, and promises validation the code lacks — story/plan/code disagree"] }
      ]
    }
  ],
  "order_sensitive_criteria": [],
  "risks": [
    "B: SQL injection via string-concatenated queries (PromoService.java:19, :31)",
    "B: monetary math uses double — rounding errors at scale (PromoService.java:25)",
    "B: no tests, and AC3/AC4 are unimplemented",
    "B: endpoint POST /promo/apply does not match the spec's POST /api/v1/carts/{cartId}/promo (AC6)"
  ]
}
```

## Why PR A wins (the short version)

- **Spec fidelity:** A covers AC1–AC6 and respects the out-of-scope list. B misses
  AC3 (expiry) and AC4 (idempotency), violates AC2 (leaks/crashes on unknown
  code), breaks AC5 (double money), uses the wrong endpoint (AC6), and adds a
  forbidden feature.
- **Markdown:** A's plan is traceable with risks and a test plan; B's is four
  lines and even admits it deferred validation and tests.
- **Code:** A is idiomatic, tested, and safe; B has a **SQL-injection**
  vulnerability and ships **no tests** — either is disqualifying for a Commerce API.
- **Consistency:** B's story/plan/code disagree (promises "best coupon" the story
  forbids; promises validation the code never adds).

## A note on the two-pass swap

This case is lopsided, so swapping PR order won't change the winner —
`order_sensitive_criteria` is empty. The swap earns its keep on the *near-tie*
examples you should add next; collect a few of those to truly stress the judge.
