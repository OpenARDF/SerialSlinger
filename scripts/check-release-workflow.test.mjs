#!/usr/bin/env node

import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const releaseWorkflow = readFileSync("docs/release-workflow.md", "utf8");
const packagingWorkflow = readFileSync("docs/packaging-and-release.md", "utf8");
const buildAndTestWorkflow = readFileSync(".github/workflows/build-and-test.yml", "utf8");
const releaseAutomation = readFileSync(".github/workflows/jdeploy-release.yml", "utf8");
const checklistTemplate = JSON.parse(readFileSync("docs/release-checklist-template.json", "utf8"));
const renovateConfig = JSON.parse(readFileSync("renovate.json", "utf8"));

function checklistDescription(id) {
  return checklistTemplate.items.find((item) => item.id === id)?.description ?? "";
}

test("development flows through the protected collector before main", () => {
  const development = readFileSync("docs/development-workflow.md", "utf8");
  const releaseDocs = [development, releaseWorkflow, packagingWorkflow].join("\n");
  assert.doesNotMatch(
    releaseDocs,
    /temporar(?:ily|y)\s+(?:suspend|relax|disable).*?(?:protect|required-pull-request|required-status-check)/isu,
  );
  assert.match(releaseWorkflow, /focused\s+`codex\/<feature>` topic branch/u);
  assert.match(releaseWorkflow, /PR into protected `Development1`/u);
  assert.match(releaseWorkflow, /pull request\s+into protected `main`/u);
  assert.match(development, /git merge --no-ff origin\/main/u);
  assert.deepEqual(renovateConfig.baseBranchPatterns, ["Development1"]);
});

test("PR routing runs in required CI and retargets trigger validation on both bases", () => {
  for (const name of ["build-and-test", "android-native-compatibility", "linux-desktop-smoke", "windows-desktop-smoke"]) {
    const workflow = readFileSync(`.github/workflows/${name}.yml`, "utf8");
    assert.match(workflow, /pull_request:\n    types: \[opened, synchronize, reopened, edited\]\n    branches: \[Development1, main\]/u);
    assert.match(workflow, /push:\n    branches: \[Development1, main\]/u);
  }
  assert.match(buildAndTestWorkflow, /fetch-depth: 0/u);
  assert.match(buildAndTestWorkflow, /node scripts\/check-branch-route\.mjs pr/u);
  assert.match(buildAndTestWorkflow, /scripts\/check-branch-route\.test\.mjs/u);
  assert.match(buildAndTestWorkflow, /scripts\/check-release-workflow\.test\.mjs/u);
});

test("release checklist ends at the protected main candidate", () => {
  assert.match(checklistDescription("merged-to-main"), /Development1 .*pull request into protected main/u);
  assert.equal(checklistDescription("tag-pushed"), "");
  assert.equal(checklistDescription("final-checklist-audit"), "");
});

test("release automation defaults to a dry run and moves metadata last", () => {
  assert.match(releaseAutomation, /workflow_dispatch:/u);
  assert.match(releaseAutomation, /default: false/u);
  assert.match(releaseAutomation, /environment: production/u);
  assert.match(releaseAutomation, /actions\/attest@/u);
  assert.doesNotMatch(releaseAutomation, /push:\s*\n\s*tags:/u);
  assert.ok(
    releaseAutomation.indexOf("publish-github-release.sh") <
      releaseAutomation.indexOf("update-jdeploy-metadata.sh"),
  );
});

test("Play deployment verifies the identity embedded in the built bundle", () => {
  const playAutomation = readFileSync(".github/workflows/android-play-deploy.yml", "utf8");
  assert.match(playAutomation, /check-android-native-compatibility\.mjs/u);
  assert.match(playAutomation, /--expected-version/u);
  assert.match(playAutomation, /--expected-package/u);
});
