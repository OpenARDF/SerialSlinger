#!/usr/bin/env node

import { execFileSync } from "node:child_process";
import { readFileSync } from "node:fs";

function git(...args) {
  return execFileSync("git", args, { encoding: "utf8" }).trim();
}

function requireRoute(condition, message) {
  if (!condition) throw new Error(message);
}

function route(mode) {
  if (mode === "pr") {
    // Actions checks out a synthetic merge. Only the submitted head proves ancestry.
    const { head, base } = JSON.parse(readFileSync(process.env.GITHUB_EVENT_PATH, "utf8")).pull_request;
    requireRoute(/^[0-9a-f]{40}$/u.test(head.sha), "Missing PR head commit.");
    return {
      branch: head.ref,
      sha: head.sha,
      target: base.ref,
      sameRepo: head.repo?.id === base.repo.id && Boolean(base.repo.id),
    };
  }

  requireRoute(["topic", "promotion", "sync"].includes(mode), "Expected topic, promotion, sync or pr.");
  requireRoute(!git("status", "--porcelain"), "Commit or set aside local changes before checking the route.");
  const branch = git("branch", "--show-current");
  requireRoute(branch, "Check out a named branch first.");
  requireRoute(branch.startsWith("codex/sync-main-") === (mode === "sync"), "Use codex/sync-main-<name> only with collector-sync-check.");
  return { branch, sha: git("rev-parse", "HEAD"), target: mode === "promotion" ? "main" : "Development1", sameRepo: true };
}

function check(mode) {
  const { branch, sha, target, sameRepo } = route(mode);
  const main = git("rev-parse", "--verify", "refs/remotes/origin/main");
  const dev = git("rev-parse", "--verify", "refs/remotes/origin/Development1");
  const tree = (commit) => git("rev-parse", commit + "^{tree}");
  const synced = git("merge-base", main, dev) === main;

  if (target === "main") {
    requireRoute(sameRepo && branch === "Development1" && sha === dev,
      "Only the current Development1 branch in this repository can be promoted to main.");
    requireRoute(synced, "Sync main into Development1 before promotion.");
    requireRoute(tree(main) !== tree(dev), "No changes to promote.");
  } else {
    requireRoute(target === "Development1" && branch !== "main" && branch !== "Development1",
      "Open a focused topic PR into Development1.");
    if (branch.startsWith("codex/sync-main-")) {
      requireRoute(!synced && sameRepo, "Sync only a new main commit from this repository.");
      requireRoute(git("show", "-s", "--format=%P", sha) === dev + " " + main,
        "Sync must merge exact origin/main into exact origin/Development1 with --no-ff.");
      requireRoute(tree(sha) === tree(dev) && tree(sha) === tree(main),
        "Sync must preserve both trees. Stop and review the divergence.");
    } else {
      requireRoute(synced, "Finish the main sync before accepting topics.");
      // Check the starting point locally. Existing PRs can rely on CI testing the merge.
      if (mode === "topic") {
        requireRoute(git("merge-base", sha, dev) === dev && sha !== dev,
          "Start a focused topic from current origin/Development1.");
      }
    }
  }
  console.log(`Verified ${branch} -> ${target} at ${sha}.`);
}

try {
  check(process.argv[2]);
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
}
