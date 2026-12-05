# PDR NNNN: Short decision title

<!--
A PDR can be edited freely while its status is Proposed. Once it is Accepted it
is frozen, because tests cite it by line number (see "Writing tests" in
docs/dev-practices.md). After acceptance, the only routine edits are changing
the value on the Status line and appending to the Supersession section at the
end of the file. Any other change needs an explicit request from the user;
otherwise write a new PDR that extends or supersedes this one.

If you find that work you are doing is contrary to an Accepted PDR, stop and
ask the user before going further (see AGENTS.md).
-->

- **Status:** Proposed
- **Decision date:** YYYY-MM-DD, or Pending
- **Decided by:** Name(s) of the person(s) who made this product decision
- **Related:** Links to issues, PRs, related PDRs, and any ADRs or docs

## Context

Describe the product situation and why a behavior decision is needed. Include
the user-facing problem, the affected workflows or surfaces, and any
constraints (compatibility with upstream Logseq, existing graphs/data, platform
differences).

## Decision

State the product behavior that was chosen, precisely enough that an agent can
implement and test it. Cover scope: what is included and what is explicitly not
affected. Record only decisions the user explicitly made; do not infer or
invent them.

## Justification

Give the user's reasoning for this behavior: the user needs, principles, or
tradeoffs that drove the choice. Quote or closely paraphrase the user's own
words where possible, and say where the reasoning came from (for example, a
thread or conversation).

## Alternatives considered

Describe the credible alternative behaviors, including keeping the current
behavior when relevant. Explain why each was not chosen.

## Consequences

Describe the effects on users and on the product: benefits, costs, edge cases,
and behaviors that now must be preserved. Note any required follow-up work,
migrations, docs, or tests (for example, an e2e test that pins the behavior).

## Supersession (optional)

Link any PDR this decision supersedes or extends. If a later PDR replaces this
one, change the Status value to Superseded on its existing line and append the
link to the replacement at the end of this section. Do not move or reword
anything else.
