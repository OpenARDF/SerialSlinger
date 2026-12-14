import assert from "node:assert/strict";
import { execFileSync, spawnSync } from "node:child_process";
import { mkdtempSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join, resolve } from "node:path";
import test from "node:test";

const script = resolve("scripts/check-branch-route.mjs");

function repository(t) {
  const cwd = mkdtempSync(join(tmpdir(), "serialslinger-route-"));
  t.after(() => rmSync(cwd, { recursive: true, force: true }));
  const git = (...args) => execFileSync("git", args, { cwd, encoding: "utf8" }).trim();
  git("init", "-q", "-b", "Development1");
  git("config", "user.email", "test@example.org");
  git("config", "user.name", "Route test");
  git("config", "commit.gpgsign", "false");
  const commit = (text) => {
    writeFileSync(join(cwd, "file"), text);
    git("add", "file");
    git("commit", "-qm", text);
    return git("rev-parse", "HEAD");
  };
  const remote = (ref, sha) => git("update-ref", "refs/remotes/origin/" + ref, sha);
  const main = commit("base");
  remote("main", main);
  const dev = commit("topic");
  remote("Development1", dev);

  function check(mode, error, pullRequest) {
    const event = join(cwd, ".git", "event.json");
    if (pullRequest) writeFileSync(event, JSON.stringify({ pull_request: pullRequest }));
    const result = spawnSync(process.execPath, [script, mode], {
      cwd, encoding: "utf8", env: { ...process.env, GITHUB_EVENT_PATH: event },
    });
    assert.equal(result.status, error ? 1 : 0, result.stderr);
    if (error) assert.match(result.stderr, error);
  }
  function pr(ref, sha, target, error, repoId = 1) {
    check("pr", error, { head: { ref, sha, repo: { id: repoId } }, base: { ref: target, repo: { id: 1 } } });
  }
  return { git, commit, remote, main, dev, check, pr };
}

test("only the current in-repository collector can promote to main", (t) => {
  const { git, commit, main, dev, check, pr } = repository(t);
  check("promotion");
  pr("Development1", dev, "main");
  pr("Development1", main, "main", /current Development1/u);
  pr("Development1", dev, "main", /current Development1/u, 2);
  pr("codex/topic", dev, "main", /current Development1/u);
  pr("main", main, "Development1", /focused topic/u);
  check("topic", /focused topic/u);
  git("switch", "-qc", "codex/task");
  const topic = commit("task");
  check("topic");
  pr("codex/task", topic, "Development1");
  pr("renovate/dependency", topic, "Development1", undefined, 2);
  git("switch", "--detach", "-q");
  check("topic", /named branch/u);
});

test("squash promotion freezes topics until an exact, unchanged two-parent sync", (t) => {
  const { git, commit, remote, main, dev, check, pr } = repository(t);
  const sync = "codex/sync-main-policy";
  git("switch", "-qc", "main", main);
  // The squash has the collector's tree but only the previous main as parent.
  const tip = git("commit-tree", dev + "^{tree}", "-p", main, "-m", "promote");
  remote("main", tip);
  pr("codex/topic", dev, "Development1", /Finish the main sync/u);
  pr("Development1", dev, "main", /Sync main/u);
  git("switch", "-qc", sync, dev);
  git("merge", "--no-ff", "-qm", "sync", tip);
  const head = git("rev-parse", "HEAD");
  check("sync");
  pr(sync, head, "Development1");
  pr(sync, head, "Development1", /this repository/u, 2);
  pr(sync, tip, "Development1", /exact origin/u);
  const changed = git("commit-tree", main + "^{tree}", "-p", dev, "-p", tip, "-m", "changed");
  pr(sync, changed, "Development1", /preserve both trees/u);
  const reversed = git("commit-tree", tip + "^{tree}", "-p", tip, "-p", dev, "-m", "reversed");
  pr(sync, reversed, "Development1", /exact origin/u);
  remote("Development1", head);
  pr("Development1", head, "main", /No changes/u);
  pr("codex/topic", dev, "Development1");
});
