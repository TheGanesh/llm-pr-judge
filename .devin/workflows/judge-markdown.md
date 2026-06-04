---
description: Compare only the markdown artifacts (story description + execution plan) of two PRs against the source spec.
---

# /judge-markdown

Judges the **planning artifacts** of two PRs. Run this standalone, or as the
markdown phase of `/judge-prs`. This phase answers: *is the plan complete,
traceable to the acceptance criteria, free of scope creep, and consistent with
the story?*

## Inputs

Ask for any that are missing:
- `PR-A`, `PR-B` — branch / PR number / folder path.
- `SPEC` — the source story (ground truth).

## Steps

1. **Load the rubric** (`.windsurf/rules/judge-rubric.md`) and the output schema
   (`docs/judge-output-schema.json`). Apply **Group B** (markdown artifacts),
   **Group D** (consistency), and the plan-visible parts of **Group A** (spec
   fidelity: does the plan cover every AC and avoid out-of-scope work?).

2. **Read the spec** and list every acceptance criterion and out-of-scope item.

3. **Collect the markdown** from each PR (the `*.md` files — typically a story
   description and an execution plan).

   // turbo
   ```bash
   # For GitHub PRs; skip if PR-A/PR-B are folder paths.
   gh pr diff "$PR_A" -- '*.md'
   gh pr diff "$PR_B" -- '*.md'
   ```

4. **Build an AC-coverage matrix.** For each AC, mark whether each PR's plan
   addresses it (and where). Missing ACs and **out-of-scope additions** are
   defects — call them out explicitly; do not reward extra scope.

5. **Score per criterion** (B1–B4, D1, A-coverage): reason first, cite the file
   and line/section, then give `option_1` / `option_2` / `tie` + confidence.

6. **Run both orderings** (swap the PRs) and reconcile: keep a winner only if both
   orderings agree, else `tie` + record in `order_sensitive_criteria`.

7. **Emit** the markdown-phase result as JSON (a subset of the full schema:
   the relevant `groups`) followed by a short readable summary, including the
   AC-coverage matrix.
