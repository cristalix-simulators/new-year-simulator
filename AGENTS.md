# AGENTS.md — new-year-simulator

Minecraft Cristalix server simulator (new year theme). Multi-module Gradle project on the `dev.matswuuu.simulator` platform (`simulator-core`).

## Agent Behavior

- Always communicate in English. Never respond in Chinese or any other language unless explicitly requested.
- Write all code comments, commit messages, documentation, plans, and TODOs in English.
- Preserve the existing language of the repository.

## Modules

| Module | Java | Build tool | Entrypoint |
|--------|------|------------|------------|
| `commons` | 8 | plain library | — |
| `plugin` | 25 | ShadowJar | `NewYearPlugin` |
| `mod` | 8 | Cristalix Bundler | `NewYearSimulatorMod` |
| `abuse-payload` | 25 | plain library | — |
| `abuse-service` | 25 | service jar | `Main` |
| `client-commons` | 8 | plain library | — |
| `event-commons` | 8 | plain library | — |
| `event-plugin` | 25 | ShadowJar | `NewYearEventPlugin` |
| `event-mod` | 8 | Cristalix Bundler | `NewYearEventMod` |

Message payload DTOs shared by the plugin (server) and the mod (client) live in `commons`, those of the arena events in `event-commons`. `abuse-payload` is server ↔ service only: it needs no `@SerializedName`.

## Wire DTOs: `@SerializedName`

The plugin writes messages with Jackson, and the mod reads them with Gson. Every class that crosses the plugin ↔ mod boundary must annotate **each instance field** with Gson's `@SerializedName("<fieldName>")`, where the value is exactly the Java field name. This keeps the JSON names stable when the mod is shrunk or obfuscated. Annotate in source even though `mod/build.gradle.kts` currently sets `annotateSerializedNames = true`; that bundler option is only a fallback.

- **Which classes:** every `*Payload`, plus every class reachable from one: nested and inner classes, element types of collections and maps, and the types of payload fields.
- **Inheritance counts:** a field typed with a supertype (`GameObject`, `IdentifiableGameObject`, `VisualObjectData`, `HintData`, `Display`, `List<? extends GameObject>`, etc.) can carry any implementation. So annotate every subclass or implementation that can appear there, e.g. anything registered in a `TypeRegistry` such as `GameObject.REGISTRY`. Annotate a field in the class that declares it. Inherited fields from `simulator-core` are annotated in that repository.
- **Which fields:** `private` and `protected` instance fields. Skip `static` fields, `transient` fields, and fields of `@UtilityClass` classes (Lombok makes them static).
- **Enums:** annotate each constant of a sent enum with its own name, e.g. `@SerializedName("SOME_CONSTANT") SOME_CONSTANT`. Fields stored on enum constants are not serialized and are not annotated.
- **Mod-only classes** that are read from server JSON need it as well.
- **Placement:** put the annotation directly above the field, after other annotations (`@NotNull`, …) and below any Javadoc.
- **Never use a value different from the field name.** Jackson ignores `@SerializedName`, so a different name would break the plugin ↔ mod contract.
- `commons` needs Gson only at compile time: declare it as `compileOnly` (add it if missing), never `implementation`/`api`. The client supplies Gson at runtime.


# Token efficiency

- Keep responses concise and focused.
- Read only files relevant to the current task.
- Avoid repeatedly reading unchanged files.
- Prefer targeted searches over full project scans.
- Do not scan assets, generated files or build directories unless required.
- Do not run builds or tests unless requested.
- Do not use subagents for simple tasks.
- Avoid unnecessary explanations and summaries.
- Do not modify unrelated code.
