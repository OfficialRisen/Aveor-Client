# Aveor Client UI / Cosmetics update (Forge 1.8.9)

This ZIP is structured with the **Gradle project at the ZIP root**. Upload the extracted contents directly to the root of your GitHub repository. The workflow is at `.github/workflows/build.yml`.

## Changes in this source build
- 41 distinct module/cosmetic pictograms in `assets/aveorclient/textures/gui/module_icons.png`, drawn at 32x32 pixels and loaded by the module cards.
- Potion HUD draws vanilla 1.8.9 potion status sprites, with a vector bottle fallback for modded effects without a status icon. Night Vision is omitted from Aveor's custom potion list only; Minecraft's actual effect remains unchanged.
- The Cosmetics tab includes a live local-player preview. Drag inside the preview to rotate the player; use the Astral Set preset for the signature loadout.
- Astral wings and cape textures are included in the correct mod resource paths. Orbiting Stars now attach to the torso/waist instead of the head.
- Existing client modules, settings, keybinds, HUD editor, and 1.8.9 Forge source remain in the project.

## Important installation distinction
This ZIP contains source code and resources, **not a precompiled updated `.jar`**. The original `aveorclient-1.1.0.jar` has intentionally been left out so it cannot be mistaken for the new build.

After pushing to GitHub, open **Actions → Build Aveor Astral Client** and wait for the workflow to finish. Download the `Aveor-Astral-Forge-1.8.9` artifact. Install the JAR inside that artifact into `.minecraft/mods` and remove the old `aveorclient-1.1.0.jar` first. Do not install both versions together.

## Build status
The source and ZIP layout are checked here. A full Forge compile was **not** run in this environment because the Gradle distribution host was unreachable. GitHub Actions performs the online dependency resolution and compile.

## Aveor 1.7 source update
- Project version is set to 1.7.0.
- Added a persisted Hide Boss Bar setting using the Forge overlay event.
- Added a persisted Low Fire setting. When enabled, the first-person fire overlay is suppressed through a mixin; the setting is intentionally not drawn as HUD text.
- Added Settings shortcuts that open the Minecraft `screenshots` folder and an Aveor-created `clips` folder. The clips shortcut is a folder location only; recording/capture functionality is not bundled.
- Existing FPS Boost remains available and continues to use the client's particle-setting optimization.

Build verification note: this environment could not download the Gradle 8.8 distribution because `services.gradle.org` was unreachable. Run `./gradlew build` locally or use the included GitHub Actions workflow to compile and verify the JAR.

- Added an Emotes tab beside Cosmetics with selectable emote previews and a Use Emote action that sends the selected `/me` chat action. Server chat plugins may be required for `/me` to display as an emote.
