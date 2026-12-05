# ADR 0001: Tests use describe/context/it and cite PDR lines

- **Status:** Accepted
- **Decision date:** 2026-12-05
- **Decided by:** Taylor Ermolov
- **Related:** [docs/pdrs/](../pdrs/), "Writing tests" in
  [docs/dev-practices.md](../dev-practices.md#writing-tests)

## Context

Product behavior in this fork is decided by the user and recorded in PDRs. A
test that pins user-facing behavior should be traceable to the decision it
checks, so that a reader can tell which behaviors are decided by the fork, which
are inherited from Logseq, and which PDR bullets have no test.

## Decision

- New tests in `src/test/` and `e2e-tests/` use RSpec-style
  `describe` / `context` / `it`. Tests in `deps/` keep using `clojure.test`.
  Existing tests are converted only when a new case is added or they are
  substantially rewritten.
- Every `it` carries a machine-readable PDR reference: a PDR number and line
  (`"0001:55"`), optionally with a `quote` that must appear on that line, or the
  opt-outs `:upstream` (UX behavior inherited from Logseq) and `:none`
  (plumbing). Unit tests put it in an attribute map (`(it {:pdr "0001:55"} ...)`),
  copied to the deftest's metadata; e2e tests pass `pdr('0001:55')` as test
  details, stored as Playwright annotations.
- Enforcement is mainly at compile or load time: the `it` macro rejects a
  missing or malformed `:pdr`, and `pdr()` rejects a malformed reference when
  the spec loads, with an auto fixture failing any e2e `it` without one.
  `bb lint:pdr-refs`, run by `bb dev:lint`, checks that each reference resolves
  to a real, non-blank, non-heading line of a non-Superseded PDR, and reports
  uncited Decision bullets without failing.
- Accepted PDRs are frozen so line references stay valid. The only routine
  edits are the Status value and an appended supersession link. This is a
  written rule, not linted.

## Justification

The user wants tests described in RSpec style and each new UX test tied to a
specific line of a PDR. The user chose machine-readable references over
comments so tools can check them, compile-time checks as the main enforcement
with the bb lint as a backstop, and an optional rather than required `quote`.
Freezing Accepted PDRs, rather than requiring quotes, is what keeps line numbers
stable; the user noted that the one edit made to an Accepted PDR (PDR 0001, in
commit c5e04d2f1) was at their explicit request.

## Alternatives considered

- **Comments above each `it`** (`;; PDR: ...`). Easy to forget and only
  checkable by parsing comments.
- **Required `quote`.** Catches drift without freezing PDRs, but adds noise to
  every test; freezing PDRs was preferred.
- **Linting PDR immutability** by diffing `docs/pdrs/` against the merge base.
  Not chosen; the rule is written down only.
- **Stable anchors in PDRs** (IDs per bullet) instead of line numbers. Not
  chosen; line numbers need no extra markup in PDRs.
- **A wrapper function as the e2e `it`.** Playwright records the caller of
  `test()` as the test's location, so a wrapper made every test appear to live
  in the wrapper file. `it` is a `test.extend()` type instead, with the
  reference in a `pdr()` details argument.

## Consequences

- A test for fork behavior that no PDR decides cannot be written until the
  user decides it; the answer goes in a new PDR that extends the old one.
- `bb lint:pdr-refs` doubles as a checklist of decided behavior that has no
  test.
