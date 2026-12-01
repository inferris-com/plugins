# Inferris Plugins

[![Java 25](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)](https://jdk.java.net/25/)
[![Gradle 9](https://img.shields.io/badge/Gradle-9.0-02303A?logo=gradle&logoColor=white)](https://gradle.org/)
[![Paper](https://img.shields.io/badge/Minecraft-Paper-2979FF)](https://papermc.io/software/paper)
[![Velocity](https://img.shields.io/badge/Minecraft-Velocity-009688)](https://papermc.io/software/velocity)

Minecraft plugins and shared libraries for the [Inferris](https://github.com/inferris-com) server network.

## Modules

| Module | Purpose |
| --- | --- |
| [`common`](common/) | Shared utilities and Inferris API client. |
| [`core-paper`](core-paper/) | Core plugin for Paper servers. |
| [`core-velocity`](core-velocity/) | Core plugin for the Velocity proxy. |

## Build

Requires JDK 25. The Gradle wrapper is included.

```sh
sh gradlew :core-paper:shadowJar :core-velocity:shadowJar
```

Plugin JARs are generated in each plugin module's `build/libs/` directory. The full `build` task also copies them into the local Inferris development servers.

## API client

The shared Java API client is generated from the OpenAPI specification in `common/src/main/openapi/`. To sync the specification from the adjacent `inferris-api` repository, run:

```sh
sh gradlew :common:syncAuthoritativeOpenApiSpecs
```
