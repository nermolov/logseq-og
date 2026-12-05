# PDR 0001: Project pages with a task-focused project view

- **Status:** Accepted
- **Decision date:** 2026-12-04
- **Decided by:** Taylor Ermolov
- **Related:** Planning conversation with Claude Code on branch `te/mods`;
  terms defined in [GLOSSARY.md](../../GLOSSARY.md)

## Context

A page that tracks a project tends to fill up with notes, meeting logs, and
other context, and its tasks get lost among them. The same thing happens in the
page's linked references, where tasks about the project are spread across
journals and other pages.

Logseq already has a compact way to show blocks without their surrounding
context: linked references. Each matching block is shown with its ancestors
collapsed into a clickable breadcrumb trail.

The user's original requirements:

- Pages can be marked as a "project", probably using a property.
- "Project" pages can have a special rendering mode that collapses all context
  around todo items in the page and in its linked references. This should be the
  same as, or similar to, the context collapsing used when rendering backlinks
  and references.

## Decision

### Marking a page as a project

- A page is a project page when its `type::` property includes `project`. Case
  is ignored, and the plain, `[[project]]` and `#project` forms all count, alone
  or in a comma-separated list.
- The property alone decides. A journal page with `type:: project` typed by hand
  is a project page.
- The page menu has a "Mark as project" item for pages that are not projects,
  and an "Unmark as project" item for project pages. The items are offered on
  every page except journal pages and whiteboards, and not on published
  (read-only) graphs.
- If the page already has other `type::` values, "Mark as project" appends
  `project` to them (for example `type:: book` becomes `type:: book, project`),
  and "Unmark as project" removes only `project`.
- `type:: project` links to a page called `project`, as property values do by
  default. That page's linked references act as an index of all project pages.

### Turning project view on and off

- Project pages open in outline view (the page's normal full outline), the same
  as any other page.
- Project pages have a project view switch at the top right of the page,
  shown only on project pages, in both the main view and the right sidebar. Project view can also be toggled
  from the command palette ("Toggle project view") and with the default
  shortcut `t v`. On a page that is not a project page, `t v` does nothing.
- Project view is off when the app starts. Once switched on for a page, it stays
  on for that page until the user switches it off or the app restarts. It
  survives navigating away and back (including the Back button), and it also
  applies when the same page is open in the right sidebar. It is not saved
  across app restarts.
- Project view and "show done" belong to the page, not to the name used to
  reach it: opening a project page through one of its aliases shows the same
  settings.
- Unmarking a page while project view is on switches it straight back to
  outline view. If the page is marked again in the same session, project view
  starts off.
- Published (read-only) graphs still offer the project view and "show done"
  switches.

### What project view shows

- Project view is a summary that rolls up the page's tasks. A task is any block
  with a task marker; all markers count.
- Only blocks that live on the page count. Tasks that appear on the page only
  through an embed or a query result are not included.
- Tasks are shown in document order.
- A task's non-task children are not shown. Non-task blocks appear only as
  breadcrumbs on the way to a task.
- A task nested under another task is shown indented under it, with any
  non-task blocks between them shown as a breadcrumb. A top-level task's
  non-task ancestors are shown as a breadcrumb too.
- A task with hidden non-task children has a collapsed-style bullet as a hint:
  a faint ring around the bullet, like a collapsed block's. Clicking the bullet
  zooms into the task as usual in Logseq, showing all its children.
- Outline collapse is ignored: tasks inside collapsed blocks and under
  collapsed tasks are all shown.
- Clicking a breadcrumb behaves exactly as clicking a breadcrumb in linked
  references does today: the view widens in place to show that block's full
  subtree, including non-task blocks and done tasks. Project view adds no
  widening behaviour of its own (for example, no "back to tasks" link).
- A project page with no tasks shows a "No tasks on this page" message in
  project view.

### Done tasks and "show done"

- A task is done when its marker is DONE, CANCELED or CANCELLED.
- Project view has a "show done" switch, shown only while project view is on.
  It starts on, so done tasks are shown by default.
- "Show done" is set per page and remembered the same way as project view: it
  keeps its setting for that page until the user changes it or the app
  restarts, including after navigating away and back and in the right sidebar.
- When "show done" is off, done tasks are hidden everywhere in project view,
  including under an open task. An open task nested under a hidden done task is
  still shown, with the done task in its breadcrumb.
- A task that stops matching disappears straight away: a task checked off with
  "show done" off disappears when it is checked, and a block whose marker is
  removed disappears when editing finishes.

### Editing in project view

- There is no "Add task" button.
- Pressing Enter on a task, in the page body or in the linked references,
  creates a new sibling block that starts as an open task, with the workflow's
  default marker (TODO, or LATER in the NOW/LATER workflow). This applies even
  when the task Enter was pressed on is done or in progress.

### Linked references

- When project view is on, the project page's linked references are filtered to
  task blocks and shown the same way as the page body: tasks without their
  non-task children, nested tasks indented, non-task ancestors as breadcrumbs,
  and "show done" applied.
- A task nested under a block that mentions the project page is included, as it
  is in linked references today.
- The existing linked-reference filters (the filter dialog and `filters::`)
  still apply on top of the task filter, and the header count shows how many
  tasks are listed.
- Pages keep the usual linked-reference order (newest journal first), with
  tasks in document order within each page.
- When project view is off, linked references behave as they do on any other
  page.

### Not affected

- Pages without `type:: project` behave exactly as before.
- Unlinked references are unchanged.

## Justification

The user's reasoning for the feature as a whole: this is a first step towards
first-class support for GTD workflows that are meshed with note taking. Users
should be able to keep one document or outline that contains both research and
todo items, and project view is an ergonomic way to roll up just the todo items.

On hiding non-task children, the user said: "the idea is for this to be a
summary/roll-up view."

The original requirements above came from the user. The user did not give
separate reasons for the other detailed choices, except where noted.

- **`type:: project` rather than `project::`:** the agent proposed this because
  many graphs already use `project::` on blocks as a link property (for example
  `project:: [[Foo]]`), and because `type::` leaves room for other page types.
  The user chose `type:: project` without giving a reason of their own.
- **Mark/Unmark menu item:** the agent proposed it as optional UI and the user
  asked for it.
- **Every other choice in the Decision section** was picked by the user from
  options the agent presented, without a separate reason.

## Alternatives considered

- **`project:: true` or `tags:: project`** to mark a page. `project::` risks
  clashing with existing block-level `project::` properties. A tag was
  mentioned but not chosen.
- **Offering "Mark as project" on journal pages.** Not chosen.
- **Treating only exact, lower-case `project` as a match.** Not chosen.
- **Suppressing the link to the `project` page.** Not chosen; it serves as an
  index.
- **Opening project pages in project view by default.** Not chosen.
- **Resetting project view every time the page is shown** (including after
  Back, and separately in the sidebar). Not chosen.
- **Saving project view or "show done" across restarts**, either on the device,
  in `logseq/config.edn`, or as a page property. Not chosen.
- **Showing each task with all its children.** Not chosen, because project
  view is meant to be a roll-up.
- **A flat list of tasks**, each with its full ancestry as a breadcrumb. Not
  chosen; nested tasks stay indented under their parent task.
- **Respecting outline collapse in project view.** Not chosen.
- **Clicking a task's bullet to widen it in place.** Not chosen; the bullet
  zooms in as usual.
- **Only open markers count.** Not chosen; all markers count, and "show done"
  hides done tasks.
- **Showing done tasks under an open task even when "show done" is off.** Not
  chosen.
- **Keeping tasks that stop matching visible until the page is left.** Not
  chosen.
- **One "show done" setting shared by all project pages**, or "show done"
  starting off. Not chosen.
- **An "Add task" button.** Not chosen; Enter on a task creates a new task.
- **Copying the source task's marker on Enter.** Not chosen; the new task is
  always open.
- **Sorting or grouping tasks by marker or priority.** Not chosen; document
  order is used.
- **Ignoring the linked-reference filters in project view**, or merging all
  referencing pages into one list. Not chosen.
- **Always filtering linked references on project pages.** Not chosen;
  filtering applies only while project view is on.
- **Toggling with the switch only**, or with a palette command but no default
  shortcut. Not chosen.

## Consequences

- Graphs that already use `type::` on pages with other values are not project
  pages unless `project` is among the values. Unmarking must leave the other
  values in place.
- Each task appears once in the page body. A nested task appears under its
  parent task, not also as a separate entry.
- Notes under a task are reachable only by zooming into the task, clicking a
  breadcrumb, or switching back to outline view.
- `t v` becomes a reserved global shortcut.
