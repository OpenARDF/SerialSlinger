# Development workflow

`main` is the default branch and the only release source. `Development1` collects
all desktop, Android, shared, build, dependency, documentation and policy work.
Use pull requests for both branches. Never push directly, force-push, reset or
delete either branch. Keep the long-lived branches when merging PRs.

Both branches require resolved review conversations and the GitHub Actions
check **Desktop, Android, lint, and release-script gates**. Formal approval is
optional. The check runs on PRs, including base changes, and on both protected
branches after merges. An existing topic can stay open as development advances.
Always review the current cumulative diff and check the latest CI result before
merging. Recheck open PRs after a promotion and sync.

## Start and return a topic

Begin with a clean checkout. On the first checkout use
`git switch --track origin/Development1` if needed.

```sh
git fetch origin
git switch Development1
git merge --ff-only origin/Development1
git status --short --branch
git switch -c codex/my-feature origin/Development1
```

Run `just check`, review the diff and commit only the intended files. Run
`just branch-route-check` on the committed topic before pushing. It fetches
both branches and checks that the topic contains the current development tip.
If the tip has advanced, review and integrate the new baseline on the topic.
Open the PR with **base Development1**. Renovate also targets this branch.
Use **Create a merge commit** to preserve topic history. A new checkout from
GitHub defaults to `main`, so always check the base.

## Promote a complete development snapshot

Pause other merges until sync finishes. On clean `Development1`, fast-forward
from the remote and run the following checks.

```sh
git fetch origin
git switch Development1
git merge --ff-only origin/Development1
just collector-preflight
git log --oneline origin/main..origin/Development1
git diff --stat origin/main origin/Development1
```

The preflight verifies the exact remote tip, a synchronized main baseline and
a nonempty change. Review the full diff and successful development checks.
Only promote when **everything** on the branch is ready. Open a PR from this
repository's `Development1` into `main`. Recheck both tips before merging.
Use **Squash and merge** to keep the release history linear. Wait for the
resulting main commit's checks. Promotion alone publishes nothing.

## Sync main back after every promotion

A squash gives the same files a new commit identity. Preserve that identity
with a single two-parent merge on a fresh topic. Replace `example` with a
unique promotion identifier.

```sh
git fetch origin
git switch -c codex/sync-main-example origin/Development1
git merge --no-ff origin/main -m "Sync main after promotion"
just collector-sync-check
git push -u origin HEAD
```

Open a PR from the sync topic into `Development1`. Expect zero changed files.
The parents must be the exact development and main tips in that order. Both
parents and the sync commit must have identical trees. If they differ or
there is a conflict, stop and investigate before merging. After CI passes,
use **Create a merge commit**. Verify both commands succeed before resuming work.

```sh
git fetch origin
git merge-base --is-ancestor origin/main origin/Development1
git diff --exit-code origin/main origin/Development1
```

Follow the [release workflow](release-workflow.md) for candidate validation,
prepublication evidence and manual deployment from the checked main commit.
