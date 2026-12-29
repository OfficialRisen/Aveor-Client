# Aveor Client 1.5.0 UI Update (Forge 1.8.9)

## Changes in this update

- Added a dedicated module icon atlas covering all 41 module/cosmetic IDs in the current source.
- Reworked the menu into a slate-dark Laby-inspired interface with sidebar, top navigation, search, bordered cards, pill toggles, and gear controls.
- Added a live third-person Cosmetics preview using the local player model and the registered cosmetic `LayerRenderer`; drag inside the preview to rotate it. Cosmetics toggles update the same local player, so the preview reflects the equipped look.
- Potion HUD retains vanilla status-effect icons and timers. Night Vision is hidden from Aveor's custom potion HUD only; Minecraft's actual Night Vision effect is not removed or altered.
- Preserves the previous Astral cosmetic renderer, texture assets, module IDs, controls, HUD editor, keybinds, and existing config file.
- Includes the original `aveorclient-1.1.0.jar` under `reference/` for provenance/backup only; do not put that reference JAR into the `mods` folder alongside the rebuilt client.

## Controls

- Right Shift: open Aveor menu
- Left Ctrl: toggle sprint by default
- B: toggle sneak
- C: hold to zoom
- Drag the 3D player inside the Cosmetics preview to rotate it

## Build

Requires JDK 17. On Windows run `gradlew.bat build`; on Linux/macOS run `chmod +x gradlew && ./gradlew build`. The JAR is written to `build/libs/`. GitHub Actions builds on pushes and pull requests.

## Notes

The uploaded original JAR contained compiled classes and no module icon image assets. This update creates a custom icon atlas for the module names and IDs retained in the current Aveor source. The project has not been runtime-tested in Minecraft in this environment; verify the GitHub Actions build and test the preview in a local Forge 1.8.9 client.
