plugins {
    `java-library`
}

repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
}

dependencies {
    // The official loader's Maven POM does not provide its full installer classpath.
    api("net.fabricmc:fabric-loader:0.20.1")
    // Match Paper's existing ASM version; keep every ASM module on the same version.
    for (module in listOf("asm", "asm-analysis", "asm-commons", "asm-tree", "asm-util")) {
        implementation("org.ow2.asm:$module:9.11.1")
    }
    implementation("net.fabricmc:sponge-mixin:0.17.5+mixin.0.8.7")
    // Production Fabric Loader already embeds MixinExtras as a nested mod.
}

val fabricRuntimeFiles = configurations.runtimeClasspath.get()
tasks.register("verifyFabricLoader") {
    group = "verification"
    inputs.files(fabricRuntimeFiles)
    doLast {
        inputs.files.files.sortedBy { it.name }.forEach { println(it.name) }
    }
}

// Standalone smoke-test mod. It is never included in the server or automatically installed.
val smokeTest = sourceSets.create("smokeTest")
configurations[smokeTest.implementationConfigurationName].extendsFrom(configurations.api.get())
configurations[smokeTest.compileOnlyConfigurationName].extendsFrom(configurations.implementation.get())
tasks.named<JavaCompile>(smokeTest.compileJavaTaskName) {
    options.compilerArgs.add("-proc:none")
}
tasks.register<Jar>("fabricSmokeMod") {
    group = "verification"
    description = "Build a standalone Fabric entrypoint and Mixin smoke-test mod."
    from(smokeTest.output)
    archiveBaseName.set("aurelion-fabric-smoke")
    archiveVersion.set("")
    destinationDirectory.set(layout.buildDirectory.dir("smoke-mod"))
}
