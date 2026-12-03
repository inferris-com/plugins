plugins {
    base
}

allprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
    }
}
