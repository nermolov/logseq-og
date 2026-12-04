# Interactive testing with Playwright

How to drive and test the running Logseq desktop (Electron) app.

## Driving the desktop app with playwright-cli

[`@playwright/cli`](https://github.com/microsoft/playwright-cli) can drive the
running Electron app by attaching to its renderer over CDP. Verified with
Electron 41.7.1 and the dev-release build.

### One-time setup

```bash
npm i -g @playwright/cli@latest      # needs Node 18+
yarn install && (cd static && yarn install)
yarn gulp:build && yarn cljs:dev-release-electron   # outputs static/electron.js
```

Building needs the Clojure CLI (`clojure`), Java and yarn. The Fedora `clojure`
package is only the language jar and will not work; use the official CLI
installer.

### Launch the app with a debug port

```bash
cd static
xvfb-run -a -s "-screen 0 1440x900x24" \
  npx electron . --no-sandbox --disable-gpu --remote-debugging-port=9222
```

Use Xvfb on a machine with no display. Do not use `--ozone-platform=headless`:
clicks and screenshots time out under it.

### Drive it

```bash
playwright-cli attach --cdp=http://localhost:9222
playwright-cli snapshot                 # accessibility tree with refs (e15, ...)
playwright-cli click e73
playwright-cli type "some text"
playwright-cli eval "location.hash"
playwright-cli screenshot --filename=out.png
playwright-cli kill-all                 # when done
```

### Gotchas

- Elements in the collapsed left sidebar are not clickable until it is opened
  (click "Toggle left sidebar" first).
- Prefer snapshot refs for clicks. `getByRole(...)` selectors timed out in
  testing where the equivalent ref worked.
- CDP only reaches the renderer. It cannot call Electron main-process APIs
  (`app.getPath`, IPC). For that, use the Playwright `_electron.launch` setup
  in `e2e-tests/fixtures.ts`.
- The app opens on an unsaved demo graph. Opening a real graph uses a native
  folder picker that CDP cannot drive; see `loadLocalGraph` in
  `e2e-tests/utils.ts` for how the e2e tests get around it.
- Do not `pkill -f` a pattern that also appears in your own command line; it
  kills your shell. Use `pkill -x electron` / `pkill Xvfb`.

## End-to-end tests

Scripted tests live in `e2e-tests/` and run with `yarn e2e-test`
(`npx playwright test`). They launch Electron directly via `_electron.launch`.
See `docs/dev-practices.md` for trace dumps and troubleshooting.
