plugins {
    // AGP stays on 8.7.x: 8.5.x is rejected by the Compose 1.9 / lifecycle 2.9 AAR metadata, and 8.6.x brings nothing but a
    // lintVital failure on the bundled org.json. Chaquopy 15.0.x (documented up to AGP 8.5) builds fine on 8.7.x and is
    // the last Chaquopy with minSdk 21 (Android 5.0).
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
    // Embedded CPython for TVBox Python sites; only applied to :app with -Pidj.python=true.
    id("com.chaquo.python") version "15.0.1" apply false
}

// TEMP DIAGNOSTIC (remove after merge38 build is green): push failure details to ci-log branch.
gradle.taskGraph.afterTask {
    val state = this.state
    if (state.failure != null) {
        runCatching {
            val f = rootProject.file("../ci-failure.txt")
            val sw = java.io.StringWriter()
            state.failure!!.printStackTrace(java.io.PrintWriter(sw))
            val extra = StringBuilder()
            listOf(rootProject.file("app/build"), java.io.File(System.getProperty("user.home"), ".kotlin"), java.io.File(System.getProperty("user.home"), ".gradle/daemon")).forEach { root ->
                root.walkTopDown().filter { it.isFile && it.length() in 1..200000 && (it.name.contains("kotlin") || it.name.endsWith(".log")) }.take(30).forEach { lf ->
                    runCatching { extra.append("\n== ").append(lf.path).append("\n").append(lf.readText().takeLast(20000)) }
                }
            }
            f.writeText("task=${path}\n" + sw.toString() + extra.toString())
            val dir = rootProject.projectDir.parentFile
            fun sh(vararg cmd: String) { ProcessBuilder(*cmd).directory(dir).redirectErrorStream(true).start().waitFor() }
            sh("git", "config", "user.email", "ci@local"); sh("git", "config", "user.name", "ci")
            sh("git", "checkout", "-B", "ci-log")
            sh("git", "add", "ci-failure.txt")
            sh("git", "commit", "-m", "ci failure log [skip ci]")
            sh("git", "push", "-f", "origin", "ci-log")
        }
    }
}
