---
description: Compare only the Java/Groovy code of two PRs against the source spec.
---

# /judge-code

Judges the **implementation** of two PRs. Run this standalone, or as the code
phase of `/judge-prs`. This phase answers: *is the code correct, tested,
idiomatic, secure, and performant — and does it actually satisfy the spec?*

## Inputs

Ask for any that are missing:
- `PR-A`, `PR-B` — branch / PR number / folder path.
- `SPEC` — the source story (ground truth).

## Steps

1. **Load the rubric** (`.windsurf/rules/judge-rubric.md`) and the output schema
   (`docs/judge-output-schema.json`). Apply **Group C** (code quality, C1–C7) and
   the implementation parts of **Group A** (A1 coverage, A2 correctness). For API
   code, weight **C6 security** heavily.

2. **Read the spec** and list the acceptance criteria, noting any that are
   security- or money-sensitive (e.g. "exact to the cent", "safe against
   injection").

3. **Collect the code** from each PR (`*.java`, `*.groovy`) including tests.

   // turbo
   ```bash
   # For GitHub PRs; skip if PR-A/PR-B are folder paths.
   gh pr diff "$PR_A" -- '*.java' '*.groovy'
   gh pr diff "$PR_B" -- '*.java' '*.groovy'
   ```

4. **Inspect against a code-review checklist**, citing `path:line` for each
   finding:
   - **Correctness (C1):** edge cases, null/empty handling, off-by-one.
   - **Tests (C2):** are there tests? Do they assert behaviour, and cover each
     rejection/failure path? A PR with no tests fails C2 — say so.
   - **Idiom (C4):** `BigDecimal` for money (not `double`/`float`), `Optional`,
     streams used well, Spring/Spock conventions.
   - **Error handling (C5):** no swallowed exceptions; safe client messages (no
     stack traces / SQL leaked).
   - **Security (C6):** parameterised queries only — flag any string-built SQL as
     an injection defect; input validation; no secrets.
   - **Performance (C7):** N+1 queries, whole-table loads, needless work.

5. **Score per criterion**: reason first, cite evidence, then `option_1` /
   `option_2` / `tie` + confidence.

6. **Run both orderings** (swap the PRs) and reconcile: keep a winner only if both
   orderings agree, else `tie` + record in `order_sensitive_criteria`.

7. **Emit** the code-phase result as JSON (the relevant `groups`) followed by a
   short readable summary highlighting any correctness/security defects, since
   those should dominate the verdict.
