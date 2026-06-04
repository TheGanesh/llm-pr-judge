---
description: Compare two Pull Requests against one source spec and emit a structured, evidence-backed verdict.
---

# /judge-prs

Orchestrates a full pairwise comparison: markdown phase + code phase, with
position-bias control, then aggregates into one weighted verdict.

## Inputs

Parse these from my message; **ask me for any that are missing**:

- `PR-A` — branch name, PR number, or a local folder path.
- `PR-B` — same forms as PR-A.
- `SPEC` — path or URL to the source story (the ground truth).

## Steps

1. **Load the rubric.** Read `.windsurf/rules/judge-rubric.md` and follow it
   exactly — it defines criteria, weights, scoring, and the mandatory bias
   controls. Read `docs/judge-output-schema.json` for the output contract.

2. **Read the source spec** from `SPEC`. Extract and list every acceptance
   criterion (AC1, AC2, …) and anything marked out of scope. You will check both
   PRs against this list.

3. **Gather artifacts for each PR.** If a PR reference is a GitHub branch/number,
   use the GitHub CLI; if it is a folder path, read the files directly.

   // turbo
   ```bash
   # GitHub PR (skip if PR-A/PR-B are folder paths)
   gh pr view  "$PR_A" --json title,body,files
   gh pr diff  "$PR_A"
   gh pr view  "$PR_B" --json title,body,files
   gh pr diff  "$PR_B"
   ```

   Split each PR's changed files into:
   - **markdown** — `*.md` (story description, execution plan), and
   - **code** — `*.java`, `*.groovy`.

4. **Markdown phase.** Apply rubric Groups **B** and **D** (and the spec-fidelity
   parts of **A** that the plan can be judged on) to the two PRs' markdown.
   Follow the same procedure as `/judge-markdown`.

5. **Code phase.** Apply rubric Groups **C** and **A** (correctness/coverage) to
   the two PRs' Java/Groovy. Follow the same procedure as `/judge-code`.

6. **Position-bias control.** Repeat steps 4–5 **with the PRs swapped**
   (B presented as Option 1). For each criterion, keep a winner **only if both
   orderings agree**; otherwise set it to `tie` and add the criterion id to
   `order_sensitive_criteria`.

7. **Aggregate.** Compute per-group `score_a`/`score_b`, then the weighted
   overall score and `margin` per the rubric. If `margin < 0.10`, set the overall
   winner to `tie` and recommend human review.

8. **Emit the verdict.**
   - First, a JSON object conforming to `docs/judge-output-schema.json`.
   - Then a readable markdown report: overall result, a per-group table, the top
     3 deciding pieces of evidence, and a `risks` list.
   - Save the report to `judge-report-<PR-A>-vs-<PR-B>.md` in the repo root.

9. **Self-check before finishing:** every claim cites `path:line` or an AC id;
   no criterion was decided on length alone; out-of-scope features were penalised,
   not rewarded.
