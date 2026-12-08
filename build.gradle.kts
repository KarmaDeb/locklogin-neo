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
    apply {
        plugin("java")
    }

    repositories {
        mavenLocal()
        mavenCentral()
    }

    if (project.name != "neo-api") {
        dependencies {
            compileOnly(project(":neo-api"))
            testImplementation(project(":neo-api"))
        }
    }

    if (project.name != "neo-api" && project.name != "neo-api-bridge") {
        dependencies {
            compileOnly(project(":neo-api-bridge"))
            testImplementation(project(":neo-api-bridge"))
        }
    }

    dependencies {
        compileOnly("org.jetbrains:annotations:26.0.2")
        compileOnly("com.google.guava:guava:33.8.0-jre")
        compileOnly("com.google.code.gson:gson:2.15.0")
    }
}

