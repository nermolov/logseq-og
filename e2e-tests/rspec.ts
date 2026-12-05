/**
 * RSpec-style describe/context/it for e2e tests.
 * See "Writing tests" in docs/dev-practices.md.
 *
 *   import { describe, context, it, pdr } from './rspec'
 *
 *   describe('Project view', () => {
 *     context('on a page that is not a project', () => {
 *       it('ignores the t v shortcut', pdr('0001:54'), async ({ page }) => { ... })
 *     })
 *   })
 *
 * Every `it` needs a `pdr(...)` details argument naming the PDR line the test
 * checks, or pdr('upstream') for UX behavior inherited from Logseq, or
 * pdr('none') for plumbing. It is stored as a `pdr` annotation, which shows in
 * reports and is read by `bb lint:pdr-refs`.
 *
 * Enforcement: `pdr()` validates its argument when the spec loads, and an `it`
 * without a `pdr` annotation fails when it runs. (Playwright specs are not
 * type-checked, and `it` cannot be a wrapper function, because Playwright takes
 * a test's file and line from whatever function calls it.)
 */
import { test } from './fixtures'

/** A PDR number and line, e.g. '0001:55'. */
export type PdrLine = `${number}:${number}`
export type PdrRef = PdrLine | { ref: PdrLine; quote?: string }
export type Pdr = PdrRef | [PdrRef, ...PdrRef[]] | 'upstream' | 'none'

const PDR_LINE = /^\d{4}:\d+$/
const HELP = "pdr() takes a PDR line like '0001:55', " +
  "{ ref: '0001:55', quote: 'text on that line' }, an array of those, " +
  "'upstream' (UX behavior inherited from Logseq) or 'none' (plumbing)"

function isRef(r: unknown): boolean {
  if (typeof r === 'string') return PDR_LINE.test(r)
  if (r && typeof r === 'object' && !Array.isArray(r)) {
    const { ref, quote, ...rest } = r as Record<string, unknown>
    return typeof ref === 'string' && PDR_LINE.test(ref) &&
      (quote === undefined || typeof quote === 'string') &&
      Object.keys(rest).length === 0
  }
  return false
}

/** Test details for `it`, carrying the test's PDR reference as annotations. */
export function pdr(ref: Pdr) {
  if (ref === 'upstream' || ref === 'none') {
    return { annotation: [{ type: 'pdr', description: ref }] }
  }
  const refs = Array.isArray(ref) ? ref : [ref]
  if (refs.length === 0 || !refs.every(isRef)) {
    throw new Error(`${HELP}, got ${JSON.stringify(ref)}`)
  }
  return {
    annotation: refs.map(r => ({
      type: 'pdr',
      description: typeof r === 'string' ? r
        : r.quote === undefined ? r.ref : `${r.ref} ${JSON.stringify(r.quote)}`,
    })),
  }
}

export const it = test.extend<{ requirePdr: void }>({
  requirePdr: [async ({ }, use, testInfo) => {
    if (!testInfo.annotations.some(a => a.type === 'pdr')) {
      throw new Error(`it('${testInfo.title}') has no PDR reference. ` +
        `Pass pdr(...) as its second argument: ${HELP}.`)
    }
    await use()
  }, { auto: true }],
})

export const describe = it.describe
export const context = it.describe
