import java.util.Properties

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

tasks.register("incrementVersion") {
    group = "versioning"
    description = "Increments PATCH (0.0.1 -> 0.0.99 -> 0.1.0) and BUILD_CODE in version.properties"
    doLast {
        val versionFile = rootProject.file("version.properties")
        val props = Properties()
        versionFile.inputStream().use { props.load(it) }

        var major = props.getProperty("MAJOR", "0").toInt()
        var minor = props.getProperty("MINOR", "0").toInt()
        var patch = props.getProperty("PATCH", "1").toInt()
        var buildCode = props.getProperty("BUILD_CODE", "1").toInt()

        patch += 1
        if (patch > 99) {
            patch = 0
            minor += 1
        }
        buildCode += 1

        props.setProperty("MAJOR", major.toString())
        props.setProperty("MINOR", minor.toString())
        props.setProperty("PATCH", patch.toString())
        props.setProperty("BUILD_CODE", buildCode.toString())

        versionFile.outputStream().use {
            props.store(it, "Apex Launcher automated version properties")
        }
        println("Bumped version to $major.$minor.$patch (build $buildCode)")
    }
}
