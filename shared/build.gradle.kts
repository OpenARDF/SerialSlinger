import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget
import org.gradle.jvm.tasks.Jar
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File
import java.util.jar.JarFile

plugins {
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.multiplatform)
}

val desktopPackageVersion = rootProject.extra["serialSlingerPackageVersion"].toString()
val desktopDisplayVersion = rootProject.extra["serialSlingerDisplayVersion"].toString()
val desktopJpackageAppVersion = rootProject.extra["serialSlingerVersion"].toString()
val desktopPackageVendor = rootProject.extra["serialSlingerVendor"].toString()
val desktopPackageDescription = rootProject.extra["serialSlingerDescription"].toString()
val desktopProjectUrl = rootProject.extra["serialSlingerProjectUrl"].toString()
val desktopLicenseLabel = rootProject.extra["serialSlingerLicenseLabel"].toString()
val desktopLicenseUrl = rootProject.extra["serialSlingerLicenseUrl"].toString()
val desktopBuildDateUtc = rootProject.extra["serialSlingerBuildDateUtc"].toString()
val generatedDesktopVersionDir = layout.buildDirectory.dir("generated/source/desktopVersion/desktopMain/kotlin")

kotlin {
    jvmToolchain(17)

    android {
        namespace = "com.openardf.serialslinger.shared"
        compileSdk = 37
        minSdk = 24
        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop")
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }

        val jvmSharedMain = create("jvmSharedMain") {
            kotlin.srcDir("src/jvmSharedMain/kotlin")
            dependsOn(commonMain.get())
        }

        val iosMain = create("iosMain") {
            dependsOn(commonMain.get())
        }

        getByName("iosX64Main") {
            dependsOn(iosMain)
        }

        getByName("iosArm64Main") {
            dependsOn(iosMain)
        }

        getByName("iosSimulatorArm64Main") {
            dependsOn(iosMain)
        }

        getByName("androidMain") {
            dependsOn(jvmSharedMain)
            dependencies {
                implementation(libs.usbserialandroid)
            }
        }

        getByName("desktopMain") {
            kotlin.srcDir(generatedDesktopVersionDir)
            dependsOn(jvmSharedMain)

            dependencies {
                implementation(libs.jserialcomm)
            }
        }

        getByName("desktopTest") {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

val generateDesktopVersionSource = tasks.register("generateDesktopVersionSource") {
    description = "Generates desktop version constants from the Gradle build version."

    inputs.properties(
        mapOf(
            "desktopDisplayVersion" to desktopDisplayVersion,
            "desktopPackageVersion" to desktopPackageVersion,
            "desktopProjectUrl" to desktopProjectUrl,
            "desktopLicenseLabel" to desktopLicenseLabel,
            "desktopLicenseUrl" to desktopLicenseUrl,
            "desktopBuildDateUtc" to desktopBuildDateUtc,
        ),
    )
    outputs.dir(generatedDesktopVersionDir)

    doLast {
        // Resolve only declared task inputs and outputs here so Gradle can serialize this task for
        // the configuration cache without retaining a reference to the Kotlin build script.
        val values = inputs.properties
        val outputFile =
            outputs.files.singleFile.resolve("com/openardf/serialslinger/app/SerialSlingerVersion.kt")
        outputFile.parentFile.mkdirs()
        outputFile.writeText(
            """
            package com.openardf.serialslinger.app

            object SerialSlingerVersion {
                const val displayVersion = "${values.getValue("desktopDisplayVersion")}"
                const val packageVersion = "${values.getValue("desktopPackageVersion")}"
                const val buildDateUtc = "${values.getValue("desktopBuildDateUtc")}"
                const val projectUrl = "${values.getValue("desktopProjectUrl")}"
                const val licenseLabel = "${values.getValue("desktopLicenseLabel")}"
                const val licenseUrl = "${values.getValue("desktopLicenseUrl")}"
            }
            """.trimIndent(),
        )
    }
}

tasks.named<Test>("desktopTest") {
    // Lets the headless regression verify the Swing listener and passive reload wiring.
    systemProperty("serialslinger.repoRoot", rootProject.projectDir.absolutePath)
}

tasks.register<JavaExec>("desktopSmokeRun") {
    group = "application"
    description = "Runs the SerialSlinger desktop smoke-test CLI."

    val desktopTarget = kotlin.targets.getByName("desktop") as KotlinJvmTarget
    val mainCompilation = desktopTarget.compilations.getByName("main")

    dependsOn(mainCompilation.compileTaskProvider)
    classpath(mainCompilation.runtimeDependencyFiles, mainCompilation.output.allOutputs)
    mainClass.set("com.openardf.serialslinger.cli.DesktopSmokeCliKt")
}

tasks.register<JavaExec>("desktopAppRun") {
    group = "application"
    description = "Runs the SerialSlinger desktop UI."

    val desktopTarget = kotlin.targets.getByName("desktop") as KotlinJvmTarget
    val mainCompilation = desktopTarget.compilations.getByName("main")

    dependsOn(mainCompilation.compileTaskProvider)
    classpath(mainCompilation.runtimeDependencyFiles, mainCompilation.output.allOutputs)
    mainClass.set("com.openardf.serialslinger.app.SerialSlingerDesktopAppKt")
    listOf(
        "serialslinger.desktopControl",
        "serialslinger.desktopControl.port",
    ).forEach { propertyName ->
        System.getProperty(propertyName)?.let { value ->
            systemProperty(propertyName, value)
        }
    }
}

val desktopTarget = kotlin.targets.getByName("desktop") as KotlinJvmTarget
val desktopMainCompilation = desktopTarget.compilations.getByName("main")
val desktopMainClass = "com.openardf.serialslinger.app.SerialSlingerDesktopAppKt"
val desktopAppName = "SerialSlinger"
val desktopPackagingIconDir = layout.projectDirectory.dir("packaging/icons")
val desktopJdeployBundleDir = layout.buildDirectory.dir("jdeploy")
val desktopJdeployLibsDir = desktopJdeployBundleDir.map { it.dir("libs") }
val desktopJdeployJarName = "SerialSlinger-jdeploy.jar"

desktopMainCompilation.compileTaskProvider.configure {
    dependsOn(generateDesktopVersionSource)
}

val packageInputDir = layout.buildDirectory.dir("packaging/input")
val packageOutputDir = layout.buildDirectory.dir("packaging/output")

fun currentOsName(): String = System.getProperty("os.name").lowercase()

fun isCurrentOs(vararg names: String): Boolean = names.any { currentOsName().contains(it.lowercase()) }

fun resolvedJpackageExecutable(): String {
    val executableName = if (isCurrentOs("windows")) "jpackage.exe" else "jpackage"
    return File(System.getProperty("java.home"), "bin/$executableName").absolutePath
}

fun resolvedJpackageFile(): File = File(resolvedJpackageExecutable())

fun resolvedDesktopPackagingIcon(): File? {
    val iconFile =
        when {
            isCurrentOs("mac") -> desktopPackagingIconDir.file("SerialSlinger.icns").asFile
            isCurrentOs("windows") -> desktopPackagingIconDir.file("SerialSlinger.ico").asFile
            else -> desktopPackagingIconDir.file("SerialSlinger.png").asFile
        }

    return iconFile.takeIf(File::isFile)
}

fun ensureCompatiblePackagingOs(vararg names: String) {
    require(isCurrentOs(*names)) {
        "This packaging task must run on ${names.joinToString(" or ")}."
    }
}

fun cleanGeneratedDesktopPackageOutputs(
    outputDir: File,
    vararg extensions: String,
) {
    outputDir
        .listFiles()
        ?.filter { file ->
            file.name == "$desktopAppName.app" ||
                extensions.any { extension -> file.name.startsWith(desktopAppName) && file.name.endsWith(extension) }
        }
        ?.forEach { file ->
            if (file.isDirectory) {
                file.deleteRecursively()
            } else {
                file.delete()
            }
        }
}

fun desktopPackagingBaseArgs(
    inputDir: File,
    outputDir: File,
): List<String> =
    buildList {
        addAll(
            listOf(
                resolvedJpackageExecutable(),
                "--name",
                desktopAppName,
                "--app-version",
                desktopJpackageAppVersion,
                "--vendor",
                desktopPackageVendor,
                "--description",
                desktopPackageDescription,
                "--dest",
                outputDir.absolutePath,
                "--input",
                inputDir.absolutePath,
                "--main-jar",
                tasks.named("desktopJar").get().outputs.files.singleFile.name,
                "--main-class",
                desktopMainClass,
            ),
        )

        resolvedDesktopPackagingIcon()?.let { iconFile ->
            addAll(
                listOf(
                    "--icon",
                    iconFile.absolutePath,
                ),
            )
        }

        if (isCurrentOs("mac")) {
            addAll(
                listOf(
                    "--java-options",
                    "-Dapple.awt.application.name=$desktopAppName",
                ),
            )
        }
    }

tasks.register("verifyDesktopPackagingEnvironment") {
    group = "distribution"
    description = "Verifies that the current JDK includes jpackage for desktop packaging."

    doLast {
        val jpackageFile = resolvedJpackageFile()
        require(jpackageFile.isFile) {
            "jpackage executable was not found at ${jpackageFile.absolutePath}. Use a full JDK that includes jpackage."
        }
        require(jpackageFile.canExecute()) {
            "jpackage executable exists but is not executable: ${jpackageFile.absolutePath}"
        }

        logger.lifecycle("Using jpackage at ${jpackageFile.absolutePath}")
        logger.lifecycle("Packaging SerialSlinger version $desktopPackageVersion")
        logger.lifecycle("Using jpackage app-version $desktopJpackageAppVersion")
    }
}

tasks.register<Sync>("stageDesktopPackageInput") {
    group = "distribution"
    description = "Stages jars for SerialSlinger desktop packaging."

    dependsOn(tasks.named("desktopJar"))

    from(desktopMainCompilation.runtimeDependencyFiles)
    from(tasks.named("desktopJar"))
    into(packageInputDir)
}

val stageDesktopJdeployLibs = tasks.register<Sync>("stageDesktopJdeployLibs") {
    group = "distribution"
    description = "Stages desktop runtime dependencies for the SerialSlinger jDeploy bundle."

    from(desktopMainCompilation.runtimeDependencyFiles)
    into(desktopJdeployLibsDir)
}

val desktopJdeployJar = tasks.register<Jar>("desktopJdeployJar") {
    group = "distribution"
    description = "Builds an executable desktop jar for jDeploy."

    dependsOn(tasks.named("desktopJar"))
    dependsOn(stageDesktopJdeployLibs)

    val desktopJarTask = tasks.named<Jar>("desktopJar")
    archiveFileName.set(desktopJdeployJarName)
    destinationDirectory.set(desktopJdeployBundleDir)

    from(desktopJarTask.map { zipTree(it.archiveFile) })

    // Declared inputs keep the manifest reproducible and configuration-cache safe.
    inputs.property(
        "jdeployRuntimeClasspath",
        desktopMainCompilation.runtimeDependencyFiles.elements.map { runtimeFiles ->
            runtimeFiles
                .map { "libs/${it.asFile.name}" }
                .sorted()
                .joinToString(" ")
        },
    )
    inputs.property("jdeployMainClass", desktopMainClass)
    inputs.property("jdeployImplementationTitle", desktopAppName)
    inputs.property("jdeployImplementationVersion", desktopPackageVersion)

    doFirst {
        val declaredInputs = inputs.properties

        manifest.attributes(
            "Main-Class" to declaredInputs.getValue("jdeployMainClass"),
            "Class-Path" to declaredInputs.getValue("jdeployRuntimeClasspath"),
            "Implementation-Title" to declaredInputs.getValue("jdeployImplementationTitle"),
            "Implementation-Version" to declaredInputs.getValue("jdeployImplementationVersion"),
        )
    }
}

tasks.register("prepareDesktopJdeployBundle") {
    group = "distribution"
    description = "Prepares the executable jar and dependency layout needed by jDeploy."

    dependsOn(stageDesktopJdeployLibs)
    dependsOn(desktopJdeployJar)
}

tasks.register("verifyDesktopJdeployBundle") {
    group = "distribution"
    description = "Verifies that the generated SerialSlinger jDeploy jar is executable and references staged dependencies."

    dependsOn(tasks.named("prepareDesktopJdeployBundle"))

    inputs.file(desktopJdeployJar.flatMap { it.archiveFile }).withPropertyName("jdeployJar")
    inputs.property("expectedMainClass", desktopMainClass)

    doLast {
        val jarFile = inputs.files.singleFile
        val expectedMainClass = inputs.properties.getValue("expectedMainClass").toString()
        require(jarFile.isFile) {
            "Expected jDeploy jar at ${jarFile.absolutePath}"
        }

        JarFile(jarFile).use { archive ->
            val manifest = archive.manifest ?: error("Generated jDeploy jar is missing a manifest.")
            val attributes = manifest.mainAttributes
            val mainClass = attributes.getValue("Main-Class")
            require(mainClass == expectedMainClass) {
                "Expected Main-Class=$expectedMainClass but found ${mainClass ?: "<missing>"}"
            }

            val classPathEntries =
                attributes
                    .getValue("Class-Path")
                    ?.split(' ')
                    ?.filter(String::isNotBlank)
                    .orEmpty()
            require(classPathEntries.isNotEmpty()) {
                "Generated jDeploy jar is missing a Class-Path manifest entry."
            }

            classPathEntries.forEach { relativePath ->
                val dependencyFile = jarFile.parentFile.resolve(relativePath)
                require(dependencyFile.isFile) {
                    "Class-Path entry $relativePath does not exist next to the generated jDeploy jar."
                }
            }
        }
    }
}

tasks.register<Exec>("desktopAppImage") {
    group = "distribution"
    description = "Builds a macOS app image for SerialSlinger using jpackage."

    dependsOn(tasks.named("stageDesktopPackageInput"))
    dependsOn(tasks.named("verifyDesktopPackagingEnvironment"))

    val inputDir = packageInputDir.get().asFile
    val outputDir = packageOutputDir.get().asFile

    doFirst {
        ensureCompatiblePackagingOs("mac")
        outputDir.mkdirs()
        cleanGeneratedDesktopPackageOutputs(outputDir)
    }

    commandLine(
        *desktopPackagingBaseArgs(inputDir, outputDir).toTypedArray(),
        "--type",
        "app-image",
    )
}

tasks.register<Exec>("desktopDmg") {
    group = "distribution"
    description = "Builds an unsigned macOS .dmg for SerialSlinger using jpackage."

    dependsOn(tasks.named("stageDesktopPackageInput"))
    dependsOn(tasks.named("verifyDesktopPackagingEnvironment"))

    val inputDir = packageInputDir.get().asFile
    val outputDir = packageOutputDir.get().asFile

    doFirst {
        ensureCompatiblePackagingOs("mac")
        outputDir.mkdirs()
        cleanGeneratedDesktopPackageOutputs(outputDir, ".dmg")
    }

    commandLine(
        *desktopPackagingBaseArgs(inputDir, outputDir).toTypedArray(),
        "--type",
        "dmg",
    )
}

tasks.register<Exec>("desktopExe") {
    group = "distribution"
    description = "Builds a Windows .exe installer for SerialSlinger using jpackage."

    dependsOn(tasks.named("stageDesktopPackageInput"))
    dependsOn(tasks.named("verifyDesktopPackagingEnvironment"))

    val inputDir = packageInputDir.get().asFile
    val outputDir = packageOutputDir.get().asFile

    doFirst {
        ensureCompatiblePackagingOs("windows")
        outputDir.mkdirs()
        cleanGeneratedDesktopPackageOutputs(outputDir, ".exe")
    }

    commandLine(
        *desktopPackagingBaseArgs(inputDir, outputDir).toTypedArray(),
        "--type",
        "exe",
        "--win-dir-chooser",
        "--win-menu",
        "--win-shortcut",
    )
}

tasks.register<Exec>("desktopMsi") {
    group = "distribution"
    description = "Builds a Windows .msi installer for SerialSlinger using jpackage."

    dependsOn(tasks.named("stageDesktopPackageInput"))
    dependsOn(tasks.named("verifyDesktopPackagingEnvironment"))

    val inputDir = packageInputDir.get().asFile
    val outputDir = packageOutputDir.get().asFile

    doFirst {
        ensureCompatiblePackagingOs("windows")
        outputDir.mkdirs()
        cleanGeneratedDesktopPackageOutputs(outputDir, ".msi")
    }

    commandLine(
        *desktopPackagingBaseArgs(inputDir, outputDir).toTypedArray(),
        "--type",
        "msi",
        "--win-dir-chooser",
        "--win-menu",
        "--win-shortcut",
    )
}
