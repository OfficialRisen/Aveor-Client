# Aveor Client — Astral Edition (Forge 1.8.9)

The Astral Edition keeps the Aveor client source and adds a one-click
signature cosmetic preset inspired by the purple Astral Wings look. Custom
high-resolution wing and cape textures are included under `assets/aveorclient`.

## Astral signature set

- Layered, animated purple wings with feather rows, custom transparent texture, and animated highlights
- Flowing purple cape with a custom satin/constellation texture, segmented sway, piping and star details
- Floating dual-ring halo with orbiting stars
- Detailed gold crown with jewels and a glint
- Floating purple cube companion with rotating orbit rings
- Additional orbiting stars around the head

The set is enabled by default on a fresh install. Existing installations
keep their saved settings. To equip it later, press Right Shift, open the
Cosmetics tab, then click **ASTRAL SET**.

## Existing client features

The source retains the existing Aveor modules, searchable compact menu,
configurable HUD widgets, HUD editor, potion icon HUD, keybind settings,
toggle sprint/sneak, zoom, main menu and existing cosmetic options.

## Controls

- Right Shift: open Aveor menu
- Left Ctrl: toggle sprint (default)
- B: toggle sneak
- C: hold to zoom (default)
- V: toggle third-person perspective

## Build

This project uses the included Gradle wrapper and Forge 1.8.9 mappings.
Run with JDK 17 available to Gradle:

    ./gradlew --no-daemon build

The built JAR is placed in `build/libs/`. GitHub Actions also builds the
project on pushes, pull requests, and manual workflow dispatches.

## Important limitations

Cosmetic geometry is generated in code and does not use external texture
assets. The effects are client-side and render on your own player model;
they are not automatically visible to other players on multiplayer servers.
The project has not been game-tested in this environment because Gradle
could not fetch its distribution/dependencies without network access.
