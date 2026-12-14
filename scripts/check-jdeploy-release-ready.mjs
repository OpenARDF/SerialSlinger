import fs from "node:fs";
import path from "node:path";
import process from "node:process";
import { execFileSync } from "node:child_process";
import { platform } from "node:os";
import { remoteVersionTagIsAllowed } from "./check-release-request.mjs";

const repoRoot = process.cwd();
const packageJsonPath = path.join(repoRoot, "package.json");
const packageLockPath = path.join(repoRoot, "package-lock.json");
const buildGradlePath = path.join(repoRoot, "build.gradle.kts");
const justfilePath = path.join(repoRoot, "Justfile");
const workflowPath = path.join(repoRoot, ".github", "workflows", "jdeploy-release.yml");
const androidPlayWorkflowPath = path.join(repoRoot, ".github", "workflows", "android-play-deploy.yml");
const buildWorkflowPath = path.join(repoRoot, ".github", "workflows", "build-and-test.yml");
const linuxSmokeWorkflowPath = path.join(repoRoot, ".github", "workflows", "linux-desktop-smoke.yml");
const windowsSmokeWorkflowPath = path.join(repoRoot, ".github", "workflows", "windows-desktop-smoke.yml");
const dependencyTodoPath = path.join(repoRoot, "docs", "dependency-update-todo.md");
const androidRegressionPath = path.join(repoRoot, "scripts", "android-regression.sh");

function fail(message) {
  console.error(message);
  process.exit(1);
}

function readFile(filePath, missingMessage) {
  if (!fs.existsSync(filePath)) {
    fail(missingMessage);
  }

  return fs.readFileSync(filePath, "utf8");
}

function extractGradleVersions(buildGradleText) {
  const baseMatch = buildGradleText.match(/serialSlingerVersion\s*=\s*"([^"]+)"/);
  if (!baseMatch) {
    fail("Could not find serialSlingerVersion in build.gradle.kts.");
  }
  const suffixMatch = buildGradleText.match(/serialSlingerVersionSuffix\s*=\s*"([^"]*)"/);
  if (!suffixMatch) {
    fail("Could not find serialSlingerVersionSuffix in build.gradle.kts.");
  }
  const baseVersion = baseMatch[1];
  const displayVersion = baseVersion + suffixMatch[1];
  const packageVersion = suffixMatch[1].length === 0 ? baseVersion : `${baseVersion}-${suffixMatch[1]}`;
  return { baseVersion, displayVersion, packageVersion };
}

function ensure(condition, message) {
  if (!condition) {
    fail(message);
  }
}

function pathSeparator() {
  return platform() === "win32" ? ";" : ":";
}

function gradleCommand() {
  return platform() === "win32" ? path.join(repoRoot, "gradlew.bat") : path.join(repoRoot, "gradlew");
}

function runGradle(args) {
  let javaHome = process.env.JAVA_HOME;
  if (!javaHome && platform() === "darwin" && fs.existsSync("/usr/libexec/java_home")) {
    javaHome = execFileSync("/usr/libexec/java_home", ["-v", "17"], { encoding: "utf8" }).trim();
  }
  ensure(Boolean(javaHome), "Set JAVA_HOME to a full JDK 17 installation.");

  const gradle = gradleCommand();
  ensure(fs.existsSync(gradle), `Gradle wrapper was not found at ${gradle}.`);

  const options = {
    cwd: repoRoot,
    stdio: "inherit",
    env: {
      ...process.env,
      JAVA_HOME: javaHome,
      PATH: `${path.join(javaHome, "bin")}${pathSeparator()}${process.env.PATH || ""}`,
    },
  };

  if (platform() === "win32") {
    execFileSync("cmd.exe", ["/d", "/c", "call", gradle, ...args], options);
    return;
  }
  execFileSync(gradle, args, options);
}

const packageJson = JSON.parse(readFile(packageJsonPath, "package.json is missing."));
const packageLock = JSON.parse(readFile(packageLockPath, "package-lock.json is missing."));
const buildGradleText = readFile(buildGradlePath, "build.gradle.kts is missing.");
const justfileText = readFile(justfilePath, "Justfile is missing.");
const workflowText = readFile(workflowPath, "The jDeploy release workflow is missing.");
const androidPlayWorkflowText = readFile(androidPlayWorkflowPath, "The Android Play deployment workflow is missing.");
const buildWorkflowText = readFile(buildWorkflowPath, "The build-and-test workflow is missing.");
const linuxSmokeWorkflowText = readFile(linuxSmokeWorkflowPath, "The Linux installed-package workflow is missing.");
const windowsSmokeWorkflowText = readFile(windowsSmokeWorkflowPath, "The Windows installed-package workflow is missing.");
const dependencyTodoText = readFile(dependencyTodoPath, "The dependency review notes are missing.");
const androidRegressionText = readFile(androidRegressionPath, "The Android hardware regression script is missing.");

const gradleVersions = extractGradleVersions(buildGradleText);
const expectedTag = `v${packageJson.version}`;

ensure(packageJson.name === "serialslinger", `Expected package.json name to be 'serialslinger', found '${packageJson.name}'.`);
ensure(/^[a-z0-9-]+$/.test(packageJson.name), "package.json name must stay lowercase and npm-safe.");
ensure(
  packageJson.version === gradleVersions.packageVersion,
  `package.json version '${packageJson.version}' does not match build.gradle.kts package version '${gradleVersions.packageVersion}'.`,
);
ensure(packageLock.version === packageJson.version, `package-lock.json version '${packageLock.version}' does not match package.json version '${packageJson.version}'.`);
ensure(packageLock.packages?.[""]?.version === packageJson.version, "package-lock.json root package version does not match package.json.");
ensure(packageJson.devDependencies?.jdeploy, "package.json is missing the local jdeploy devDependency.");
ensure(packageJson.scripts?.["jdeploy:local-smoke"], "package.json is missing the installed-package smoke command.");
const requiredLauncherDependencies = ["node-fetch", "shelljs", "tar", "yauzl"];
const bundledDependencies = packageJson.bundledDependencies || packageJson.bundleDependencies || [];
for (const dependencyName of requiredLauncherDependencies) {
  ensure(packageJson.dependencies?.[dependencyName], `package.json is missing launcher dependency ${dependencyName}.`);
  ensure(bundledDependencies.includes(dependencyName), `package.json must bundle launcher dependency ${dependencyName}.`);
}
// npm ignores overrides on bundled packages. Keep the CLI's ShellJS separate
// and check the resolved tree so a lockfile refresh cannot restore glob 7.
const locked = packageLock.packages;
ensure(packageJson.overrides?.jdeploy?.shelljs === "0.9.2" &&
  locked["node_modules/jdeploy/node_modules/shelljs"]?.version === "0.9.2",
  "Expected the isolated jDeploy CLI ShellJS dependency.");
ensure(locked["node_modules/shelljs"]?.version === "0.10.0" && locked["node_modules/tar"]?.version === "8.1.7",
  "Check the bundled ShellJS and tar versions before publishing.");
ensure(!Object.keys(locked).some((key) => /node_modules\/(glob|inflight)$/.test(key)),
  "The deprecated glob and inflight dependencies must stay out of the launcher and CLI.");
ensure(dependencyTodoText.includes("jDeploy " + packageJson.devDependencies.jdeploy), "Document the pinned jDeploy version.");
ensure(workflowText.includes("workflow_dispatch:"), "The jDeploy release workflow must be manually dispatched.");
ensure(workflowText.includes("runs-on: macos-26"), "The release workflow must use the pinned macos-26 runner.");
ensure(workflowText.includes("fetch-depth: 0"), "The release workflow must fetch full tag history for safe retries.");
ensure(workflowText.includes('node-version: "24"'), "The release workflow must use Node 24.");
ensure(workflowText.includes("check-release-request.mjs"), "The release workflow must validate its manual main-branch request.");
ensure(workflowText.includes("environment: production"), "The publication job must use the protected production environment.");
ensure(workflowText.includes("inputs.publish == true"), "Publication must require the explicit publish input.");
ensure(workflowText.includes("jdeploy:release-preflight"), "The release workflow must run the jDeploy preflight.");
ensure(workflowText.includes("prepare-jdeploy-github-release.mjs"), "The release workflow must use the local jDeploy release preparer.");
ensure(workflowText.includes("prepare-jdeploy-macos-installers.sh"), "The release workflow must finalize macOS assets locally.");
ensure(workflowText.includes("release-manifest.mjs create"), "The release workflow must create immutable asset evidence.");
ensure(workflowText.includes("actions/attest@"), "The release workflow must attest the final assets.");
ensure(workflowText.includes("publish-github-release.sh"), "The release workflow must use the guarded publisher.");
ensure(workflowText.includes("update-jdeploy-metadata.sh"), "The release workflow must update moving metadata separately.");
ensure(!workflowText.includes("shannah/jdeploy@"), "The release workflow must not use the mutable jDeploy action.");
ensure(!workflowText.includes("@master"), "The release workflow must not use actions from a moving master branch.");
ensure(
  workflowText.indexOf("publish-github-release.sh") < workflowText.indexOf("update-jdeploy-metadata.sh"),
  "Moving jDeploy metadata must be updated only after versioned release publication.",
);
ensure(androidPlayWorkflowText.includes("environment: android-play-internal"), "Play deployment must use its protected environment.");
ensure(androidPlayWorkflowText.includes("default: false"), "Play deployment must default to a discarded validation edit.");
ensure(androidPlayWorkflowText.includes("publish-google-play-internal.mjs"), "Play deployment must use the official-API client.");
ensure(
  androidPlayWorkflowText.includes("ANDROID_UPLOAD_KEYSTORE_BASE64") &&
    androidPlayWorkflowText.includes("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON"),
  "Play deployment must load its signing and API credentials from protected secrets.",
);

ensure(buildWorkflowText.includes(":shared:desktopTest"), "The build workflow must run desktop tests.");
ensure(buildWorkflowText.includes(":shared:testAndroidHostTest"), "The build workflow must run Android host tests.");
ensure(buildWorkflowText.includes(":androidApp:testDebugUnitTest"), "The build workflow must run Android application tests.");
ensure(buildWorkflowText.includes(":androidApp:assembleDebugAndroidTest"), "The build workflow must assemble Android instrumentation tests.");
ensure(buildWorkflowText.includes(":androidApp:lintRelease"), "The build workflow must run Android release lint.");
ensure(buildWorkflowText.includes(":androidApp:bundleRelease"), "The build workflow must build the Android release bundle.");
ensure(buildWorkflowText.includes("node --test"), "The build workflow must run release-script tests.");
ensure(buildWorkflowText.includes("scripts/static-check.sh"), "The build workflow must run static repository checks.");
ensure(
  buildWorkflowText.includes("scripts/check-android-instrumentation-results.test.mjs"),
  "The build workflow must test the Android instrumentation result guard.",
);
ensure(
  justfileText.includes("node scripts/check-android-instrumentation-results.mjs"),
  "The Android instrumentation recipe must reject empty or incomplete device results.",
);
ensure(androidRegressionText.includes("restore_on_exit"), "The Android hardware regression must restore settings after failures.");
ensure(
  androidRegressionText.includes("same unit that supplied the clone template"),
  "The Android hardware regression must verify same-device clone protection.",
);

ensure(linuxSmokeWorkflowText.includes("runs-on: ubuntu-24.04"), "The Linux smoke must use the pinned Ubuntu 24.04 runner.");
ensure(linuxSmokeWorkflowText.includes("init.defaultBranch main"), "The Linux smoke must avoid checkout initialization warnings.");
ensure(linuxSmokeWorkflowText.includes("xvfb-run"), "The Linux smoke must provide an AWT display.");
ensure(linuxSmokeWorkflowText.includes("npm run jdeploy:local-smoke"), "The Linux workflow must run the installed-package smoke.");
ensure(windowsSmokeWorkflowText.includes("runs-on: windows-2025"), "The Windows smoke must use the pinned Windows 2025 runner.");
ensure(windowsSmokeWorkflowText.includes("npm run jdeploy:local-smoke"), "The Windows workflow must run the installed-package smoke.");
ensure(windowsSmokeWorkflowText.includes(".\\gradlew.bat --stop"), "The Windows smoke must stop Gradle before cache save.");
ensure(
  fs.existsSync(path.join(repoRoot, "scripts", "prepare-jdeploy-macos-installers.sh")),
  "The local macOS jDeploy installer preparation script is missing.",
);
ensure(
  fs.existsSync(path.join(repoRoot, "scripts", "check-release-notes.mjs")),
  "The release-notes validation script is missing.",
);
for (const scriptName of [
  "check-release-request.mjs",
  "check-release-checklist.mjs",
  "jdeploy-local-smoke.mjs",
  "prepare-jdeploy-github-release.mjs",
  "prepare-jdeploy-macos-installers.sh",
  "publish-google-play-internal.mjs",
  "publish-github-release.sh",
  "release-manifest.mjs",
  "update-jdeploy-metadata.sh",
]) {
  ensure(fs.existsSync(path.join(repoRoot, "scripts", scriptName)), `Required release script is missing: ${scriptName}`);
}
for (const requiredPath of [
  "scripts/static-check.sh",
  "scripts/verify-android-signing.sh",
  "scripts/build-signed-bundle.sh",
  "scripts/check-android-instrumentation-results.mjs",
  "scripts/check-android-instrumentation-results.test.mjs",
  "docs/android-upload-certificate.sha256",
  "docs/release-checklist-template.json",
]) {
  ensure(fs.existsSync(path.join(repoRoot, requiredPath)), `Required release gate file is missing: ${requiredPath}`);
}
const macosRepairScript = readFile(
  path.join(repoRoot, "scripts", "prepare-jdeploy-macos-installers.sh"),
  "The local macOS jDeploy installer preparation script is missing.",
);
const githubPublishScript = readFile(
  path.join(repoRoot, "scripts", "publish-github-release.sh"),
  "The guarded GitHub release publisher is missing.",
);
ensure(
  githubPublishScript.includes('release_notes_path="docs/release-notes/$release_tag.md"') &&
    githubPublishScript.includes("--notes-file"),
  "The guarded publisher must use the checked versioned release notes.",
);
ensure(
  macosRepairScript.includes("shared/packaging/icons/SerialSlinger.icns"),
  "The macOS installer repair script must use SerialSlinger.icns.",
);
ensure(
  macosRepairScript.includes("app.xml"),
  "The macOS installer repair script must patch installer app.xml icon metadata.",
);
ensure(
  macosRepairScript.includes("codesign --force --deep --sign -"),
  "The macOS installer repair script must re-sign the final customized app bundle.",
);
ensure(
  macosRepairScript.includes("codesign --verify --deep --strict"),
  "The macOS installer repair script must verify the final signed app bundle.",
);
ensure(!macosRepairScript.includes("gh release"), "macOS installer preparation must finish before any GitHub upload.");
const macosSignIndex = macosRepairScript.indexOf("codesign --force --deep --sign -");
const macosVerifyIndex = macosRepairScript.indexOf("codesign --verify --deep --strict");
const macosArchiveIndex = macosRepairScript.indexOf('tar -czf "$work_dir/patched.tgz"');
const macosRoundTripIndex = macosRepairScript.indexOf('codesign --verify --deep --strict --verbose=2 "$archived_app"');
ensure(
  macosSignIndex < macosVerifyIndex && macosVerifyIndex < macosArchiveIndex && macosArchiveIndex < macosRoundTripIndex,
  "The macOS installer must be signed before archiving and verified again after archive extraction.",
);

const existingTagOutput = execFileSync(
  "git",
  ["ls-remote", "--tags", "origin", `refs/tags/${expectedTag}`, `refs/tags/${expectedTag}^{}`],
  { cwd: repoRoot, encoding: "utf8" },
).trim();
const existingTagRefs = existingTagOutput
  .split("\n")
  .filter(Boolean)
  .map((line) => line.split(/\s+/u));
const existingTagCommit =
  existingTagRefs.find(([, ref]) => ref?.endsWith("^{}"))?.[0] ?? existingTagRefs[0]?.[0] ?? "";

// A local pre-release run rejects an existing version. An exact same-commit
// workflow retry is the one intentional exception after publication has begun.
ensure(
  remoteVersionTagIsAllowed(existingTagCommit, process.env, expectedTag),
  `Git tag '${expectedTag}' already exists on origin.`,
);

for (const testScript of [
  "scripts/check-branch-route.test.mjs",
  "scripts/check-android-instrumentation-results.test.mjs",
  "scripts/classify-ci-changes.test.mjs",
  "scripts/check-release-checklist.test.mjs",
  "scripts/check-release-request.test.mjs",
  "scripts/check-release-workflow.test.mjs",
  "scripts/jdeploy-local-smoke.test.mjs",
  "scripts/prepare-jdeploy-macos-installers.test.mjs",
  "scripts/prepare-jdeploy-github-release.test.mjs",
  "scripts/publish-google-play-internal.test.mjs",
  "scripts/publish-github-release.test.mjs",
  "scripts/release-manifest.test.mjs",
  "scripts/update-jdeploy-metadata.test.mjs",
]) {
  execFileSync(process.execPath, ["--test", testScript], { cwd: repoRoot, stdio: "inherit" });
}

runGradle(["prepareDesktopJdeployBundle", "verifyDesktopJdeployBundle"]);

console.log(
  [
    "jDeploy release preflight passed.",
    `Package: ${packageJson.name}@${packageJson.version}`,
    `Gradle base version: ${gradleVersions.baseVersion}`,
    `Gradle display version: ${gradleVersions.displayVersion}`,
    `Gradle package version: ${gradleVersions.packageVersion}`,
    `Target tag: ${expectedTag}`,
    "Workflow target: GitHub releases",
    "Desktop jDeploy bundle: prepared and verified",
  ].join("\n"),
);
