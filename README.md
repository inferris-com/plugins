# Inferris Plugins

[![Java 25](https://img.shields.io/badge/Java-25-465C71?logo=openjdk&logoColor=white)](https://jdk.java.net/25/) [![Gradle 9](https://img.shields.io/badge/Gradle-9.0-465C71?logo=gradle&logoColor=white)](https://gradle.org/) [![Paper](https://img.shields.io/badge/Paper-server-465C71)](https://papermc.io/software/paper) [![Velocity](https://img.shields.io/badge/Velocity-proxy-465C71)](https://papermc.io/software/velocity)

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

[![OpenAPI 3.1.0](https://img.shields.io/badge/OpenAPI-3.1.0-465C71?logo=openapiinitiative&logoColor=white)](common/src/main/openapi/api.yaml) [![Inferris API 1.0.0](https://img.shields.io/badge/Inferris_API-1.0.0-465C71)](common/src/main/openapi/api.yaml)

The shared Java API client is generated from the Inferris API 1.0.0 specification (OpenAPI 3.1.0), available in [YAML](common/src/main/openapi/api.yaml) and [JSON](common/src/main/openapi/api.json).

To sync the specification from the adjacent `inferris-api` repository, run:

```sh
sh gradlew :common:syncAuthoritativeOpenApiSpecs
```
