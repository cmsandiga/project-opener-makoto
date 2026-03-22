# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

Project Opener Makoto is an IntelliJ Platform plugin (Kotlin) that lets users quickly find and open projects by name. Users configure root directories to scan, then press Ctrl+Alt+Shift+O to search/open any detected project. It targets IntelliJ 2025.1+ (sinceBuild 251) and JVM 21.

## Build Commands

```bash
./gradlew runIde          # Launch sandbox IDE with plugin installed
./gradlew buildPlugin     # Build distributable .zip (output: build/distributions/)
./gradlew build           # Full build including tests
./gradlew test            # Run unit and integration tests
```

## Architecture

All source is in `src/main/kotlin/com/makoto/projectopener/`. Five files, single package:

- **GoToProjectAction** — The entry point. An `AnAction` registered via `plugin.xml` that discovers projects on a pooled thread, then shows a filterable popup (JBPopupFactory) on the EDT. Opens selected project via `ProjectUtil.openOrImport`.
- **ProjectDiscoveryService** — Application-level `@Service` that scans configured root directories up to 3 levels deep. A directory is a "project" if it contains any indicator file (`.idea/`, `build.gradle`, `build.gradle.kts`, `pom.xml`, `settings.gradle`, `settings.gradle.kts`, `package.json`, `go.mod`, `Cargo.toml`, `pyproject.toml`, `CMakeLists.txt`). Skips dot-dirs (except `.idea`), `node_modules`, `build`, `target`, `.git`. Configured root directories are never treated as projects themselves.
- **ProjectOpenerSettings** — Persistent `@State` service storing user config (`projectsRootPaths` list and `forceOpenInNewWindow` boolean) in `projectOpener.xml`.
- **ProjectOpenerConfigurable** — Settings UI under Settings → Tools → Project Opener Makoto. Uses `ToolbarDecorator` for add/remove path list and a checkbox.
- **ProjectInfo** — Data class holding project `name` and `path`.

Plugin registration is in `src/main/resources/META-INF/plugin.xml`.

## Key Design Details

- Project scanning happens synchronously in `scanForProjects` with a depth limit of 3. Root directories are skipped from project matching (even if they contain `.idea/`). When a child directory matches a project indicator, it is added and its children are **not** scanned further (early return).
- The popup uses `setNamerForFiltering` for type-to-filter and `setFilterAlwaysVisible(true)`.
- Uses IntelliJ Platform Gradle Plugin v2 (`org.jetbrains.intellij.platform` v2.7.1).
- Kotlin stdlib is NOT bundled (per `kotlin.stdlib.default.dependency=false` in gradle.properties); it relies on the IDE's bundled Kotlin runtime.
