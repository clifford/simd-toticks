plugins {
    id("java")
    id("application")
    id("me.champeau.jmh") version "0.7.3"
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

// SBE configuration
val sbeVersion = "1.32.0"
val sbeSchemaDir = file("${projectDir}/src/main/resources/sbe")
val sbeGeneratedDir = file("${layout.buildDirectory.get().asFile}/generated/sbe")

configurations {
    create("sbe")
}

dependencies {
    // Aeron & Aeron Archive dependencies
    val aeronVersion = "1.48.5"
    implementation("io.aeron:aeron-all:${aeronVersion}")
    implementation("io.aeron:aeron-archive:${aeronVersion}")

    // Test dependencies
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")

    // Other dependencies
    implementation("net.jqwik:jqwik:1.8.0")
    implementation("org.slf4j:slf4j-api:2.0.9")
    implementation("org.apache.logging.log4j:log4j-core:2.21.1")
    implementation("org.apache.logging.log4j:log4j-slf4j2-impl:2.21.1")

    // JMH dependencies
    jmh("org.openjdk.jmh:jmh-core:1.37")
    jmh("org.openjdk.jmh:jmh-generator-annprocess:1.37")

    // SBE dependencies
    implementation("uk.co.real-logic:sbe-all:${sbeVersion}")
    "sbe"("uk.co.real-logic:sbe-all:${sbeVersion}")
}

jmh {
    iterations.set(5)
    warmupIterations.set(2)
    fork.set(2)

    jvmArgs.addAll(listOf(
        "--add-opens", "java.base/jdk.internal.misc=ALL-UNNAMED",
        "--add-opens", "java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-exports", "java.base/jdk.internal.misc=ALL-UNNAMED"
    ))
    // Set specific benchmark to run by default
    includes.addAll(listOf("RateCountBench"))
}

// Task to generate SBE codecs
tasks.register<JavaExec>("generateSbe") {
    group = "sbe"
    description = "Generate SBE codecs from schema files"

    dependsOn(configurations.getByName("sbe"))

    classpath = configurations.getByName("sbe")
    mainClass.set("uk.co.real_logic.sbe.SbeTool")

    args = listOf(
        sbeSchemaDir.absolutePath,
        "--outputDir=${sbeGeneratedDir.absolutePath}",
        "--javaPackage=org.example.sbe",
        "--javaGenerateInterfaces=true"
    )

    inputs.dir(sbeSchemaDir)
    outputs.dir(sbeGeneratedDir)

    doFirst {
        sbeGeneratedDir.mkdirs()

        if (!sbeSchemaDir.exists()) {
            sbeSchemaDir.mkdirs()
            println("Created SBE schema directory: ${sbeSchemaDir.absolutePath}")
            println("Please place your .xml schema files in this directory")
            throw GradleException("No SBE schema directory found. Please add .xml schema files to ${sbeSchemaDir.absolutePath}")
        }

        val schemaFiles = sbeSchemaDir.listFiles { _, name -> name.endsWith(".xml") }
        if (schemaFiles == null || schemaFiles.isEmpty()) {
            println("No .xml schema files found in ${sbeSchemaDir.absolutePath}")
            throw GradleException("No .xml schema files found. Please add schema files to ${sbeSchemaDir.absolutePath}")
        }

        // Set system properties for SBE tool configuration
        systemProperty("sbe.output.dir", sbeGeneratedDir.absolutePath)
        systemProperty("sbe.java.generate.interfaces", "true")
        systemProperty("sbe.target.language", "Java")

        // Add all XML files as arguments
        args = schemaFiles.map { it.absolutePath }

        println("Generating SBE codecs for files: ${schemaFiles.map { it.name }}")
    }}

// Task to clean generated SBE files
tasks.register<Delete>("cleanSbe") {
    group = "sbe"
    description = "Clean generated SBE files"
    delete(sbeGeneratedDir)
}

// Make sure SBE generation runs before compilation
tasks.compileJava {
    dependsOn("generateSbe")
}

// Clean SBE files when cleaning project
tasks.clean {
    dependsOn("cleanSbe")
}

tasks.test {
    useJUnitPlatform()
}

sourceSets {
    main {
        java {
            srcDirs("src/main/java", sbeGeneratedDir)
        }
        resources {
            srcDirs("src/main/resources")
        }
    }
}
