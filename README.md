# llm-pr-judge

An **LLM-as-judge** that compares two Pull Requests against the same source of
truth (a story/spec today, a human-authored *golden dataset* tomorrow) and tells
you **which one is better, and why** — with evidence, not vibes.

It is delivered as a set of [Windsurf](https://windsurf.com) workflows you invoke
with a slash command (`/judge-prs`), backed by a version-controlled **rubric**
(the judge's "constitution"). It is built for **Spec-Driven Development**: each PR
carries both *markdown* artifacts (story description + execution plan) and
*Java/Groovy* code, and the judge grades both.

> **Mental model (for Java folks):** you are implementing a semantic
> `Comparator<PullRequest>`. A normal comparator's `compare(a, b)` is exact and
> deterministic; this one is fuzzy, so we constrain it with a written rubric and
> neutralise the model's known biases — the same way a clear `Comparator`
> contract is what makes sorting stable and trustworthy.

---

## Why this exists

In Spec-Driven Development your agent often produces (or chooses between) multiple
candidate implementations. You need a **repeatable, auditable** way to decide
which candidate best fulfils the spec — across *both* the planning artifacts and
the code. Eyeballing two PRs doesn't scale and isn't consistent. A judge with a
fixed rubric does.

```mermaid
flowchart LR
    S[Source story.md<br/>the ground truth] --> J{{LLM Judge<br/>+ rubric}}
    A[PR A<br/>plan.md + Java/Groovy] --> J
    B[PR B<br/>plan.md + Java/Groovy] --> J
    J --> V[Structured verdict<br/>winner + evidence + risks]
    V --> G[Your SDD agent<br/>or a human reviewer]
```

## What it judges

The judge runs in **two phases** (you can run either on its own):

1. **Markdown comparison** (`/judge-markdown`) — story description + execution
   plan. *Is the plan complete, traceable to the acceptance criteria, free of
   scope creep, and does it match the code that was actually delivered?*
2. **Code comparison** (`/judge-code`) — the Java/Groovy. *Is it correct,
   tested, idiomatic, secure, and performant?*

`/judge-prs` runs both and aggregates them into one weighted verdict.

## Repository layout

```
llm-pr-judge/
├── README.md                       ← you are here
├── .windsurf/
│   ├── rules/
│   │   └── judge-rubric.md          ← THE ASSET: criteria, weights, scoring, bias rules
│   └── workflows/
│       ├── judge-prs.md             ← /judge-prs   (orchestrates both phases)
│       ├── judge-markdown.md        ← /judge-markdown (story + plan only)
│       └── judge-code.md            ← /judge-code  (Java/Groovy only)
├── docs/
│   ├── concepts.md                  ← LLM-as-judge, explained (why before how)
│   ├── architecture.md              ← how the pieces fit and how to scale
│   └── judge-output-schema.json     ← the verdict contract (a DTO for your agent)
└── examples/
    └── apply-promo-code/            ← one story, two competing PRs
        ├── source/story.md          ← the ground-truth spec
        ├── pr-a/                     ← the strong PR (plan + Java + Spock tests)
        ├── pr-b/                     ← the weak PR (vague plan + buggy code, no tests)
        └── expected-verdict.md      ← the "answer key" (also used to grade the judge)
```

## Quick start (in Windsurf)

1. Open this repo in Windsurf so Cascade picks up `.windsurf/`.
2. Make sure the GitHub CLI is authenticated: `gh auth status`.
3. In Cascade, run:

   ```
   /judge-prs  PR-A=<branch-or-#>  PR-B=<branch-or-#>  SPEC=<path-or-url>
   ```

   To try it without real PRs, point it at the worked example:

   ```
   /judge-prs  PR-A=examples/apply-promo-code/pr-a \
               PR-B=examples/apply-promo-code/pr-b \
               SPEC=examples/apply-promo-code/source/story.md
   ```

The judge prints a structured verdict (conforming to
[`docs/judge-output-schema.json`](docs/judge-output-schema.json)) plus a readable
markdown report.

## The rubric at a glance

| Group | Weight | The question it answers |
|-------|:------:|--------------------------|
| **A — Spec fidelity** | 35% | Does it actually satisfy every acceptance criterion, and nothing it shouldn't? |
| **B — Markdown artifacts** | 20% | Are the story & execution plan complete, clear, and faithful to the code? |
| **C — Code quality** | 30% | Correct, tested, idiomatic Java/Groovy, secure, performant? |
| **D — Cross-artifact consistency** | 15% | Do story ↔ plan ↔ code all tell the same story? |

Full definitions, weights, and scoring rules live in
[`.windsurf/rules/judge-rubric.md`](.windsurf/rules/judge-rubric.md). Tune them
there — that file *is* the product.

## How it stays honest

LLM judges have well-documented failure modes; this one mitigates them by design
(see [docs/concepts.md](docs/concepts.md)):

- **Position bias** → every comparison is run twice with the PRs swapped; a
  criterion only has a winner if *both* passes agree.
- **Verbosity bias** → the rubric forbids rewarding length over substance.
- **Hallucinated evidence** → every judgment must cite `file:line` from the diff.
- **Inconsistency** → low temperature + reason-before-verdict + structured output.

## Scaling this up

`expected-verdict.md` in each example is an "answer key" — collect enough of them
and you can **grade the judge itself** (does it agree with human labels?), tune
the rubric, and even run an ensemble of models. CI integration and the
golden-dataset (reference-based) mode are covered in
[docs/architecture.md](docs/architecture.md).

## Roadmap

- [x] Pairwise PR comparison (A vs B) against a source story
- [x] Separate markdown and code phases
- [ ] Reference-based mode: grade a PR against a human golden answer
- [ ] GitHub Action: auto-judge on PR open, post the verdict as a comment
- [ ] Meta-eval harness: score the judge against the `expected-verdict.md` labels

## License

MIT — see [LICENSE](LICENSE).
