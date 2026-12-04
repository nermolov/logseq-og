# AGENTS.md

Logseq OG: an Electron/web outliner written in ClojureScript (Rum + DataScript),
built with shadow-cljs and gulp. Guidance for agents editing this repo.

## Orientation
- [CODEBASE_OVERVIEW.md](CODEBASE_OVERVIEW.md): tech stack, folder map, data flow.
  Most code is in `src/main/frontend/` (components, handlers); Electron code is in
  `src/electron/` and `src/main/electron/`; the plugin API is in `src/main/logseq/`.
- State: document data lives in DataScript; UI state lives in atoms, and Rum components subscribe to both.

## Product decisions (PDRs)
- [pdr/](pdr/) holds product decision records: product *behavior* decisions the
  user explicitly made, with their justification. Copy
  [pdr/PDR_TEMPLATE.md](pdr/PDR_TEMPLATE.md) to `pdr/NNNN-short-title.md` (next
  free number).
- Read relevant PDRs before changing user-facing behavior, and follow them.
- Write a PDR only when the user explicitly decides a product behavior (or asks
  for one). Never invent decisions or justification; record the user's reasoning.
  Technical/architecture choices are not PDRs.
- To change a recorded decision, only do so at the user's direction, and supersede the
  old PDR rather than editing it silently.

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
    datalog lint, translation lint, spell checker (`typos.toml`).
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
