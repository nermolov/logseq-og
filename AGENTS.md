# AGENTS.md

Logseq OG: an Electron/web outliner written in ClojureScript (Rum + DataScript),
built with shadow-cljs and gulp. Guidance for agents editing this repo.

## Orientation
- [CODEBASE_OVERVIEW.md](CODEBASE_OVERVIEW.md): tech stack, folder map, data flow.
  Most code is in `src/main/frontend/` (components, handlers); Electron code is in
  `src/electron/` and `src/main/electron/`; the plugin API is in `src/main/logseq/`.
- State: document data lives in DataScript; UI state lives in atoms, and Rum components subscribe to both.

## Product decisions (PDRs)
- [docs/pdrs/](docs/pdrs/) holds product decision records: product *behavior*
  decisions the user explicitly made, with their justification. Copy
  [docs/pdrs/PDR_TEMPLATE.md](docs/pdrs/PDR_TEMPLATE.md) to
  `docs/pdrs/NNNN-short-title.md` (next free number).
- Read relevant PDRs before changing user-facing behavior, and follow them.
- Write a PDR only when the user explicitly decides a product behavior (or asks
  for one). Never invent decisions or justification; record the user's reasoning.
  Technical/architecture choices are not PDRs; they go in ADRs (below).
- A PDR is frozen once its status is Accepted, because tests cite its line
  numbers. Do not edit an Accepted PDR unless the user explicitly asks. The only
  routine edits are changing the value on the Status line and appending a
  supersession link at the end of the file; neither shifts earlier lines.
- To change a recorded decision, only do so at the user's direction: write a new
  PDR that supersedes the old one. If a needed behavior is not decided by any
  PDR, ask the user, then record the answer in a new PDR that extends the old one.
- **If you find that what you are implementing is contrary to a PDR, stop
  working and ask the user.** This covers a request that conflicts with a PDR,
  a PDR whose assumptions turn out to be false (for example, it describes
  existing behavior the code does not have), and a PDR that cannot be met as
  written. Do not choose a side or work around it, even temporarily.

## Architecture decisions (ADRs)
- [docs/adrs/](docs/adrs/) holds architecture decision records: technical choices
  that are hard to reverse, surprising without context, and the result of a real
  trade-off. Copy [docs/adrs/ADR_TEMPLATE.md](docs/adrs/ADR_TEMPLATE.md) to
  `docs/adrs/NNNN-short-title.md` (next free number). Skip an ADR when any of the
  three is missing.
- Follow existing ADRs. Unlike PDRs, an ADR may be set aside without asking
  first when that is needed to do what the user asked, within reason: a small,
  local departure, not a reversal of the architecture. When you do:
  - leave a code comment at the departure naming the ADR and saying why, e.g.
    `;; Departs from ADR 0003 (...): <reason>`;
  - tell the user about it in your reply;
  - if the departure replaces the decision rather than making a local exception,
    write a new ADR that supersedes the old one.

## Build & run
- [docs/develop-logseq.md](docs/develop-logseq.md): requirements, `yarn watch`
  (browser at http://localhost:3001), desktop dev, REPL (nREPL on 8701).
- Needs Node + yarn and the *official* Clojure CLI. The Fedora `clojure` package
  is just the language jar and will not work. `flake.nix` provides a dev shell.
- Launch and drive the real app: [docs/playwright-interactive-testing.md](docs/playwright-interactive-testing.md)
  (Xvfb + `--remote-debugging-port`, `playwright-cli`).

## Quality checks (run before finishing)
- [docs/dev-practices.md](docs/dev-practices.md) is the reference for all of this.
  - Lint everything: `bb dev:lint` (needs babashka). Individual linters: clj-kondo,
    `bb lint:carve` (unused vars), `bb lint:large-vars`, namespace docstrings,
    datalog lint, translation lint, `bb lint:pdr-refs` (PDR references in tests),
    spell checker (`typos.toml`).
  - Writing tests: new tests use `describe`/`context`/`it`, and every `it` cites
    the PDR line it checks (or `:upstream` / `:none`). See "Writing tests" in
    dev-practices.md before adding a test.
  - Unit tests: `yarn test` (shadow-cljs runner); focus, autorun, REPL and DB-test
    variants are described there.
  - E2E tests: `yarn e2e-test` (Playwright, `e2e-tests/`). If they fail on the
    first run, clear `~/.logseq`, `~/.config/Logseq` and `./tmp/`. Traces go to `e2e-dump/`.
  - Naming, logging, spec validation and security practices are also in that file.

## Touching specific areas
- UI strings / i18n: [docs/contributing-to-translations.md](docs/contributing-to-translations.md)
  (add keys to the dictionary; the translation lint checks them).
- Accessibility: [docs/accessibility.md](docs/accessibility.md).
- Shared libraries in `deps/`; each README states its constraints. Most are also
  run under nbb-logseq, so keep them CLJS/nbb compatible:
  [common](deps/common/README.md) (no logseq deps), [db](deps/db/README.md),
  [graph-parser](deps/graph-parser/README.md), [publishing](deps/publishing/README.md),
  [shui](deps/shui/README.md) (UI components).
- shadcn-based React components: [packages/ui/README.md](packages/ui/README.md).
- Plugin SDK (`@logseq/libs`): [libs/README.md](libs/README.md).
- Platform builds, only if relevant: [mobile](docs/develop-logseq-on-mobile.md) ·
  [iOS fastlane](ios/App/fastlane/README.md) · [Windows](docs/develop-logseq-on-windows.md) ·
  [Docker web app](docs/docker-web-app-guide.md).

## Ignore
Vendored or content-only: `tldraw/`, `src/resources/tutorials/`, `deps/shui/shui-graph/`.
