import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	id("net.fabricmc.fabric-loom")
	id("org.jetbrains.kotlin.jvm") version "2.4.21"
}

base {
	archivesName.set("marguhl-hideandseek")
}

tasks.withType<AbstractArchiveTask>().configureEach {
	archiveVersion.set(providers.gradleProperty("mod_version"))
}

version = "${providers.gradleProperty("mod_version").get()}+${providers.gradleProperty("minecraft_version").get()}"

val buildingVersion: String = providers.gradleProperty("building_version").get()
val buildingFolder: String? = providers.environmentVariable("BUILDING_DOWNLOAD_FOLDER")
	.orElse(providers.gradleProperty("building_download_folder"))
	.orNull
	?.trim()
	?.ifEmpty { null }
val bundlesBuilding: Boolean = BuildingMod(layout.projectDirectory.dir("libs").asFile, buildingVersion, buildingFolder).prepare()
if (!bundlesBuilding) {
	logger.warn("sniffa-building $buildingVersion is not bundled: set BUILDING_DOWNLOAD_FOLDER or building_download_folder, deco will be missing")
}

repositories {
	flatDir {
		dirs("libs")
	}
	maven("https://maven.wispforest.io/releases/")
	maven("https://jitpack.io")
	maven("https://api.modrinth.com/maven")
	maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1")
}

loom {
	splitEnvironmentSourceSets()

	mods {
		register("hideandseek") {
			sourceSet(sourceSets.main.get())
			sourceSet(sourceSets.getByName("client"))
		}
	}

	runs {
		named("client") {
			vmArgs("-XX:+IgnoreUnrecognizedVMOptions", "-XX:+AllowEnhancedClassRedefinition")

			vmArgs("-Ddevauth.enabled=true")

			vmArgs("-Ddevauth.configDir=devauth")
		}

		create("clientAlt") {
			client()
			configName = "Minecraft Client (Alt)"

			runDir = "run-alt"

			vmArgs("-XX:+IgnoreUnrecognizedVMOptions", "-XX:+AllowEnhancedClassRedefinition")
			vmArgs("-Ddevauth.enabled=true")

			vmArgs("-Ddevauth.configDir=../run/devauth")

			vmArgs("-Ddevauth.account=alt")
		}
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")
	implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")

	implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
    implementation("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")

    implementation("maven.modrinth:geckolib:${providers.gradleProperty("geckolib_version").get()}")

    implementation("io.wispforest:owo-lib:${providers.gradleProperty("owo_version").get()}")

    include("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")

    include("maven.modrinth:geckolib:${providers.gradleProperty("geckolib_version").get()}")

    include("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")

    include("io.wispforest:owo-lib:${providers.gradleProperty("owo_version").get()}")

    if (bundlesBuilding) {
        include("studio.sniffa:sniffa-building:$buildingVersion")
        localRuntime("studio.sniffa:sniffa-building:$buildingVersion")
    }

    runtimeOnly("me.djtheredstoner:DevAuth-fabric:1.2.2")
}

tasks.processResources {
	val version = version
	inputs.property("version", version)

	filesMatching("fabric.mod.json") {
		expand("version" to version)
	}
}

tasks.withType<JavaCompile>().configureEach {
	options.release = 25

	options.encoding = "UTF-8"
}

kotlin {
	compilerOptions {
		jvmTarget = JvmTarget.JVM_25
	}
}

java {
	withSourcesJar()

	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
	val projectName = project.name
	inputs.property("projectName", projectName)

	from("LICENSE") {
		rename { "${it}_$projectName" }
	}
}
