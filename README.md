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
