plugins {
    application

}

group = "com.tag"

val lwjglVersion = "3.4.3"
val lwjglModules = listOf("lwjgl", "lwjgl-glfw", "lwjgl-opengl", "lwjgl-openal", "lwjgl-stb")

// jar name -> LWJGL natives name
val platforms = mapOf(
    "windows-x64"   to "natives-windows",
    "windows-x32"   to "natives-windows-x86",
    "linux-x64"     to "natives-linux",
    "linux-aarch64" to "natives-linux-arm64",
    "linux-arm32"   to "natives-linux-arm32",
    "macos-x64"     to "natives-macos",
    "macos-aarch64" to "natives-macos-arm64",
)

val os = System.getProperty("os.name").lowercase()
val arm = System.getProperty("os.arch") == "aarch64"
val hostNatives = when {
    os.contains("win") -> "natives-windows"
    os.contains("mac") -> if (arm) "natives-macos-arm64" else "natives-macos"
    else               -> if (arm) "natives-linux-arm64" else "natives-linux"
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(platform("org.lwjgl:lwjgl-bom:$lwjglVersion"))
    for (module in lwjglModules) {
        implementation("org.lwjgl:$module")
        runtimeOnly("org.lwjgl:$module::$hostNatives")
    }
    implementation("org.joml:joml:1.10.7")
    implementation("org.json:json:20240205")

    testImplementation(platform("org.junit:junit-bom:5.14.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "game.Main"
}

tasks.test {
    useJUnitPlatform()
}

for ((name, natives) in platforms) {
    val nativesConfig = configurations.create("natives-$name")
    for (module in lwjglModules) {
        dependencies.add(nativesConfig.name, "org.lwjgl:$module:$lwjglVersion:$natives")
    }

    tasks.register<Jar>("jar-$name") {
        group = "release"
        archiveFileName = "Demon_Lord-$name.jar"
        destinationDirectory = layout.buildDirectory.dir("release")
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE

        manifest {
            attributes(
                "Main-Class" to "game.Main",
                "Enable-Native-Access" to "ALL-UNNAMED",
            )
        }

        from(sourceSets.main.get().output)
        from(configurations.runtimeClasspath.map { jars ->
            jars.filter { !it.name.contains("natives") }.map { zipTree(it) }
        })
        from(nativesConfig.elements.map { jars -> jars.map { zipTree(it) } })

        exclude("META-INF/INDEX.LIST", "META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "**/module-info.class")
    }
}

tasks.register("release") {
    group = "release"
    description = "Builds the jar for every platform"
    dependsOn(platforms.keys.map { "jar-$it" })
}