# Ancient Warfare 2 - Minecraft 1.20.1 Port

This is an unofficial community port of Ancient Warfare 2 for Minecraft 1.20.1 Forge. It restores the original mod's research, automation, NPC, warehouse, torque, structure, vehicle, and siege systems in a single `ancientwarfare` mod.

The port is based on the GPL-licensed Ancient Warfare 2 project by Shadowmage and its later maintainers. It is not an official release by the original authors. Existing worlds should be backed up before installing or updating the mod.

## Model Reconstruction and Fabric Preparation

All model files used by this 1.20.1 port were newly recreated with AI-assisted tools and workflows. They are not redistributed CodeChickenLib model files. This work was undertaken to remove the old model-rendering dependency on CodeChickenLib, which is unavailable on Fabric, and to make a future Fabric port technically possible.

This statement applies to the newly recreated model geometry and animations. It does not erase or replace attribution for legacy Ancient Warfare textures, skins, structures, designs, or other contributed assets. Those credits remain listed in `CREDITS.md`.

## Requirements

- Minecraft 1.20.1
- Forge 47.x
- GeckoLib 4.x for Minecraft 1.20.1

## Installation

Place `ancientwarfare-0.1.0-porting.jar` and the matching GeckoLib Forge JAR in the instance's `mods` directory. Do not install source archives or files ending in `.disabled` as mods.

## Build

Java 17 is required. From the project root:

```text
./gradlew build
```

On Windows:

```text
gradlew.bat build
```

Release outputs are written to:

- `build/libs/ancientwarfare-0.1.0-porting.jar`
- `build/libs/ancientwarfare-0.1.0-porting-sources.jar`
- `build/distributions/ancientwarfare-0.1.0-porting-source.zip`

The source ZIP contains the Gradle wrapper, build scripts, Java sources, runtime resources, editable Blockbench models, model-generation tools, license, and credits. Build output, local run data, caches, backups, and machine-specific files are excluded.

## Project Status

This port is playable but remains a modified work in active development. Some behavior differs from the 1.12.2 release, and not every old integration or world-generation edge case has been restored. Report issues against the 1.20.1 port rather than the original project.

## Original Project

- Upstream source: https://github.com/P3pp3rF1y/AncientWarfare2
- Original author: shadowmage45 (John Cummens)
- Later maintainer: P3pp3rF1y

See `CREDITS.md` for structure, skin, art, and additional contributor attribution. See `MODEL_NOTICE.md` for the complete model-reconstruction declaration.

## License

Ancient Warfare 2 and this modified port are distributed under the GNU General Public License, version 3 or any later version. See `LICENSE.txt`.

Copyright (C) 2013-2015 Shadowmage and the respective contributors.

This is a modified 1.20.1 port. The original authors are not responsible for defects introduced by the port.
