@file:Suppress("UnstableApiUsage")

plugins {
    id("dev.kikugie.loom-back-compat")
    // `maven-publish`
}

val isObfuscated = !loomx.isUnobfuscated

version = "${property("mod.version")}+mc${sc.current.version}"
base.archivesName = (property("mod.name") as String).lowercase().replace(" ", "-")

val requiredJava = when {
    sc.current.parsed >= "26.0" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    sc.current.parsed >= "1.17" -> JavaVersion.VERSION_16
    else -> JavaVersion.VERSION_1_8
}

repositories {
    if (isObfuscated) {
        maven("https://maven.parchmentmc.org") {
            name = "ParchmentMC"
        }
        maven("https://maven.gegy.dev/releases/") {
            name = "Gegy"
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")

    if (isObfuscated) {
        mappings(loom.layered {
            officialMojangMappings()
            parchment("org.parchmentmc.data:parchment-${property("parchment")}@zip")
            if (hasProperty("mojbackward"))
                mappings("dev.lambdaurora:yalmm-mojbackward:${property("mojbackward")}")
        })
    }

    modImplementation("net.fabricmc:fabric-loader:${property("mod.fabric_loader")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api")}")
}

loom {
    splitEnvironmentSourceSets()

    mods {
        create("${property("mod.id")}") {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }

    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json") // Useful for interface injection

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shares the run directory between versions
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava
}

tasks {
    processResources {
        // Add LICENSE file into the jar
        from(rootProject.file("LICENSE")) {
            rename(
                "LICENSE", "LICENSE_${
                    project.property("mod.name").toString().replace(" ", "-")
                }"
            )
        }

        val mcDep = (project.findProperty("mc_dep_fabric") ?: project.property("mc_dep")) as String
        inputs.property("id", project.property("mod.id"))
        inputs.property("name", project.property("mod.name"))
        inputs.property("version", project.property("mod.version"))
        inputs.property("fabric_loader", project.property("mod.fabric_loader"))
        inputs.property("minecraft", mcDep)

        val props = mapOf(
            "id" to project.property("mod.id"),
            "name" to project.property("mod.name"),
            "version" to project.property("mod.version"),
            "fabric_loader" to project.property("mod.fabric_loader"),
            "minecraft" to mcDep
        )

        filesMatching("fabric.mod.json") { expand(props) }
    }

    register<Copy>("buildAndCollect") {
        description = $$"Builds the version into a shared folder in `build/libs/${mod version}/`"
        group = "build"
        from(loomx.modJar.map { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${project.property("mod.version")}"))
        dependsOn("build")
    }
}

/*
// Publishes builds to a maven repository under `com.example:template:0.1.0+mc`
publishing {
    repositories {
        maven("https://maven.example.com/releases") {
            name = "myMaven"
            // To authenticate, create `myMavenUsername` and `myMavenPassword` properties in your Gradle home properties.
            // See https://stonecutter.kikugie.dev/wiki/tips/properties#defining-properties
            credentials(PasswordCredentials::class.java)
            authentication {
                create<BasicAuthentication>("basic")
            }
        }
    }

    publications {
        create<MavenPublication>("mavenJava") {
            groupId = "${property("mod.group")}.${property("mod.id")}"
            artifactId = property("mod.id") as String
            version = project.version

            from(components["java"])
        }
    }
}
 */
