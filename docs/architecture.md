# Architecture & how to scale

This judge is intentionally small: three moving parts plus examples. Everything
that matters is data (the rubric and the examples), not code — that's what makes
it easy to grow and to share.

## The parts

```
Rubric (rules)  ──►  Workflows (runner)  ──►  Verdict (schema)
   the contract        the orchestration        the DTO your agent consumes
        ▲                                              │
        └──────────────  Examples (labels) ◄───────────┘
                  tune the contract against known-good answers
```

| Part | File(s) | Role | Java analogy |
|------|---------|------|--------------|
| **Rubric** | `.windsurf/rules/judge-rubric.md` | Criteria, weights, scoring, bias rules | The `Comparator` contract |
| **Workflows** | `.windsurf/workflows/*.md` | Gather → evaluate (twice) → reconcile → emit | The service that *runs* the comparator |
| **Schema** | `docs/judge-output-schema.json` | The verdict's shape | A DTO / response record |
| **Examples** | `examples/**` | One story + two PRs + an answer key | Test fixtures + expected values |

## Scaling move #1 — grade the judge (meta-evaluation)

This is the big one. Each example ships an `expected-verdict.md` — a human
"answer key". Treat the judge like code under test:

```
for each example:
    run /judge-prs on its two PRs
    compare the judge's winner to expected-verdict.md
report: agreement %, and which criteria the judge gets wrong
```

That agreement number is your judge's **accuracy**. Now rubric changes stop being
guesswork: tweak a weight or a criterion, re-run, and see whether agreement went
up or down. You've turned prompt-tuning into a regression test. (In eval terms,
the answer keys are your *labelled dataset* and agreement-with-human is your
metric — the same loop as growing a JUnit suite.)

Aim to collect 20–50 labelled examples spanning easy wins, near-ties, and "both
are bad" cases. Near-ties are where judges fail most, so over-sample them.

## Scaling move #2 — the golden-dataset (reference) mode

Today the anchor is "the other PR". To grade a single PR against a human golden
answer, you only change the *anchor*, not the rubric:

- Add a `GOLD=<path>` input.
- In the workflow, instead of "A vs B", score each PR's **distance from gold**
  per the same criteria, then rank.

Because the criteria are written about the spec (not about "the other PR"), they
carry over unchanged. Design the rubric this way from day one (it already is).

## Scaling move #3 — CI integration (auto-judge on PR open)

Wire the judge into GitHub so every PR gets a verdict comment. Sketch:

```yaml
# .github/workflows/judge.yml  (sketch)
on:
  pull_request:
    types: [opened, synchronize]
jobs:
  judge:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Run the judge
        env: { GH_TOKEN: ${{ secrets.GITHUB_TOKEN }} }
        run: |
          # invoke your judge runner (CLI/agent) against this PR vs the
          # baseline branch, using SPEC from the linked story, then:
          gh pr comment "$PR_NUMBER" --body-file judge-report.md
```

Keep the rubric and schema as the source of truth; CI just calls the same logic
non-interactively.

## Scaling move #4 — trust through redundancy

- **Ensemble of judges:** run two different models and only auto-act when they
  agree; disagreement → human review. (Cheap insurance against one model's quirk.)
- **Confidence gating:** the schema already carries `margin` and per-criterion
  `confidence`. Auto-promote only on `margin ≥ 0.10` *and* high confidence; route
  the rest to a human. This is how you scale throughput without losing trust.
- **Cost control:** the two-pass swap doubles calls. Run the cheap markdown phase
  first; if one PR is already clearly non-compliant on spec fidelity, you can stop
  before the more expensive code phase.

## Anti-patterns to avoid

- **One giant prompt.** Keep the rubric out of the workflow (Windsurf workflows
  cap ~12k chars, and a shared rubric is reusable by your SDD agent directly).
- **Pointwise-only.** Absolute 1–5 scores drift; keep pairwise as the spine.
- **Trusting a single run.** Without the swap, you're measuring position bias.
- **Untestable verdicts.** If it's not structured, your agent can't gate on it
  and you can't meta-evaluate it.
