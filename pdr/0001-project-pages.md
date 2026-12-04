# PDR 0001: Project pages with a task-focused project view

- **Status:** Accepted
- **Decision date:** 2026-12-04
- **Decided by:** Taylor Ermolov
- **Related:** Planning conversation with Claude Code on branch `te/mods`

## Context

A page that tracks a project tends to fill up with notes, meeting logs, and
other context, and its tasks get lost among them. The same thing happens in the
page's linked references, where tasks about the project are spread across
journals and other pages.

Logseq already has a compact way to show blocks without their surrounding
context: linked references. Each matching block is shown with its own children,
and its ancestors are collapsed into a clickable breadcrumb trail.

The user's original requirements:

- Pages can be marked as a "project", probably using a property.
- "Project" pages can have a special rendering mode that collapses all context
  around todo items in the page and in its linked references. This should be the
  same as, or similar to, the context collapsing used when rendering backlinks
  and references.

## Decision

**Marking a page as a project**

- A page is a project page when its page properties include `type:: project`.
- The page menu has a "Mark as project" item for pages that are not projects,
  and an "Unmark as project" item for project pages. These add or remove the
  `type:: project` property.

**Project view**

- Project pages open in the normal document view, the same as any other page.
- Project pages have a control that switches between the normal view and
  project view. Project view is off when the app starts, and the user switches
  it on manually.
- Once switched on for a page, project view stays on for that page until the
  user switches it off or the app restarts. It survives navigating away and
  back (including the Back button), and it also applies when the same page is
  open in the right sidebar. It is not saved across app restarts.
- In project view, the page body shows only the page's task blocks. Each task
  is shown with its children, and the context around it is collapsed the same
  way, or nearly the same way, as in linked references (ancestors shown as a
  breadcrumb).
- A task block is any block with a task marker. All markers count, including
  done and cancelled ones (for example TODO, DOING, LATER, NOW, WAITING, DONE,
  CANCELED).
- Project view has a "show done" toggle that controls whether completed tasks
  are shown. It starts on, so completed tasks are shown by default.
- "Show done" is set per page and remembered the same way as project view: it
  keeps its setting for that page until the user changes it or the app
  restarts, including after navigating away and back and in the right sidebar.
  It is not saved across restarts.
- Tasks appear in document order.

**Linked references**

- When project view is on, the project page's linked references are filtered
  to task blocks and rendered with the same collapsed context.
- When project view is off, linked references behave as they do on any other
  page.

**Not affected**

- Pages without `type:: project` behave exactly as before.
- Unlinked references are unchanged.

## Justification

The user's reasoning for the feature as a whole: this is a first step towards
first-class support for GTD workflows that are meshed with note taking. Users
should be able to keep one document or outline that contains both research and
todo items, and project view is an ergonomic way to roll up just the todo items.

The original requirements above came from the user. The user did not give
separate reasons for the detailed choices below, except where noted.

- **`type:: project` rather than `project::`:** the agent proposed this because
  many graphs already use `project::` on blocks as a link property (for example
  `project:: [[Foo]]`), and because `type::` leaves room for other page types.
  The user chose `type:: project` without giving a reason of their own.
- **All markers count, with a "show done" toggle:** user decision; no reason
  given.
- **Document order:** user decision; no reason given.
- **Opens in document view; project view and "show done" remembered per page
  only until restart; "show done" starts on:** user decision; no separate
  reason given.
- **Linked references filtered only in project view:** user decision; no reason
  given.
- **Mark/Unmark menu item:** the agent proposed it as optional UI and the user
  asked for it.

## Alternatives considered

- **`project:: true` or `tags:: project`** to mark a page. `project::` risks
  clashing with existing block-level `project::` properties. A tag was
  mentioned but not chosen.
- **Only open markers count.** Not chosen; all markers count, and the "show
  done" toggle hides completed tasks instead.
- **Sorting or grouping tasks by marker or priority.** Not chosen; document
  order is used.
- **Opening project pages in project view by default.** Not chosen; project
  view is switched on manually.
- **Resetting project view every time the page is shown** (including after
  Back, and separately in the sidebar). Not chosen; it is remembered until the
  app restarts.
- **One "show done" setting shared by all project pages.** Not chosen; it is
  set per page.
- **"Show done" starting off.** Not chosen; it starts on.
- **Saving project view or "show done" across restarts**, either on the device,
  in `logseq/config.edn`, or as a page property. Not chosen. A page property
  would also have meant that clicking a display toggle edits the page's file.
- **Always filtering linked references on project pages.** Not chosen;
  filtering applies only while project view is on.

## Consequences

- Graphs that already use `type::` on pages with other values are not project
  pages. Unmarking a page must only remove `type:: project`, not other `type::`
  values.
- A task nested under another task should appear once, inside its parent's
  subtree, not also as a separate entry.
- In linked references, a task nested under a block that mentions the project
  page is included, as it is in linked references today.
