plugins {
    id("java")
}

group = "com.github.karmadeb"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

subprojects {
    repositories {
        mavenCentral()
    }

    pluginManager.withPlugin("java") {
        dependencies {
            testImplementation(platform("org.junit:junit-bom:6.0.0"))
            testImplementation("org.junit.jupiter:junit-jupiter")
            testRuntimeOnly("org.junit.platform:junit-platform-launcher")

            if (project.name != "neo-api") {
                compileOnly(project(":neo-api"))
                testImplementation(project(":neo-api"))
            }

            if (project.name != "neo-api" && project.name != "neo-api-bridge") {
                compileOnly(project(":neo-api-bridge"))
                testImplementation(project(":neo-api-bridge"))
            }

            compileOnly("org.jetbrains:annotations:26.0.2")
            compileOnly("com.google.guava:guava:33.8.0-jre")
            compileOnly("com.google.code.gson:gson:2.15.0")
            compileOnly("org.slf4j:slf4j-api:1.7.36")
        }

        tasks.withType<Test>().configureEach {
            useJUnitPlatform()
        }
    }
}

