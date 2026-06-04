# LLM-as-judge, explained (why before how)

This doc is the teaching layer. If you're strong in Java/Spring but new to AI
evaluation, start here. We'll build the idea up from things you already know.

## 1. The problem: comparison without an `equals()`

In a unit test you write:

```java
assertEquals(expected, actual);   // exact, deterministic, trivially repeatable
```

That works because equality is *exact*. But "did this PR fulfil the story well?"
has no `equals()`. Two correct implementations can look completely different.
Quality is **semantic and graded**, not binary.

So we need a *comparator* whose judgment is semantic:

```java
interface PrJudge {
    Verdict compare(PullRequest a, PullRequest b, SourceSpec source);
}
```

An LLM can implement that `compare(...)`. The catch: left unconstrained, it is
inconsistent and biased. The entire craft of LLM-as-judge is **constraining it**
so the verdict is repeatable and defensible — exactly like writing a clear
`Comparator` contract so `Collections.sort` is stable.

## 2. Three modes (know which one you're in)

| Mode | The question | Java analogy | We use it for |
|------|--------------|--------------|----------------|
| **Pairwise** | "Is A or B better?" | `Comparator.compare(a, b)` | Comparing 2 PRs (today) |
| **Reference-based** | "How close is X to the gold answer?" | `assertEquals(golden, x)` but fuzzy | Golden dataset (future) |
| **Pointwise** | "Score X from 1–5" | a quality gate / threshold | Absolute minimum-bar checks |

### Why we lead with pairwise

Asking a model to score one PR "7/10" requires it to hold a **stable internal
scale**. It doesn't — the same PR might be 6 today and 8 tomorrow. It's like
asking two interviewers to independently score a candidate 1–10: their absolute
numbers drift, but ask them "was Candidate A or B stronger?" and they usually
agree. **Relative judgment is more reliable than absolute scoring.** This is a
consistent finding across the industry's evaluation work (pairwise "arena"-style
comparison is the standard for ranking models for exactly this reason). So:
prefer pairwise verdicts; treat any 1–5 scores as advisory.

## 3. The rubric is the contract

A `Comparator` without a documented contract produces "works on my machine"
sorting. An LLM judge without a **rubric** produces "works on my prompt" verdicts.

The rubric ([`.windsurf/rules/judge-rubric.md`](../.windsurf/rules/judge-rubric.md))
fixes:

- **what** to evaluate (the criteria),
- **how much** each thing matters (the weights),
- **how** to score and aggregate, and
- **how to behave** under the model's known biases.

It is version-controlled and reviewed like any other contract. When you tune it,
you re-run the examples to make sure you didn't regress. The rubric *is* the
product; the workflows are just the runner.

## 4. The biases — and the fixes baked into the workflow

These are real, measured failure modes. Treat them like null-pointer hazards: you
defend against them by construction.

| Bias | What it does | Our fix |
|------|--------------|---------|
| **Position bias** | Favours whichever PR is shown first (sometimes last) | Run the comparison **twice with PRs swapped**; a criterion keeps a winner only if both runs agree. Disagreement → `tie`. |
| **Verbosity bias** | Favours the longer plan / more code | Rubric explicitly forbids rewarding length; prefer the simplest solution that meets the spec. |
| **Self-preference** | Favours output in its own "style" | Judge substance against the spec, not style. |
| **Inconsistency** | Same input, different verdict across runs | Low temperature + reason-before-verdict + structured output. |
| **Hallucinated evidence** | Invents a flaw or a strength | Every judgment **must cite `file:line`** (or an AC id). No citation → claim dropped. |

The two-pass swap is the single most important habit. It roughly doubles cost but
turns "the model liked the first one" into a result you can trust.

## 5. Reason first, then verdict, then structure

We force the judge to:

1. **Reason** — write the evidence for a criterion *before* naming a winner.
   (Stating the conclusion first lets the model rationalise it afterward.)
2. **Decide** — `option_1` / `option_2` / `tie` + a confidence level.
3. **Serialise** — emit JSON matching
   [`judge-output-schema.json`](judge-output-schema.json).

Why JSON? Because a verdict your **SDD agent** can act on must be a DTO, not
prose:

```java
if (verdict.overall().margin() < 0.10) {
    escalateToHuman(verdict);          // too close to call
} else {
    promote(verdict.overall().winner());
}
```

A wall of text can't drive that branch; a typed object can.

## 6. Putting it together (the flow)

```mermaid
sequenceDiagram
    participant U as You / SDD agent
    participant W as /judge-prs workflow
    participant R as Rubric (rules)
    participant M as LLM judge
    U->>W: PR-A, PR-B, SPEC
    W->>R: load criteria + weights + bias rules
    W->>M: markdown phase (B, D, A-coverage)
    W->>M: code phase (C, A-correctness)
    W->>M: re-run both phases with PRs SWAPPED
    M-->>W: per-criterion winners + evidence
    W->>W: reconcile (agree? else tie) + weight + margin
    W-->>U: JSON verdict + readable report
```

## 7. Where to go next

- See the rubric for the exact criteria and weights:
  [`judge-rubric.md`](../.windsurf/rules/judge-rubric.md).
- See a real comparison play out (one story, two PRs, an answer key):
  [`examples/apply-promo-code/`](../examples/apply-promo-code/).
- See how to grade the judge itself and scale this:
  [`architecture.md`](architecture.md).
