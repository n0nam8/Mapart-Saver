# <img src="src/main/resources/assets/maparthelper/icon.png" width="96" alt="icon"> Mapart Helper — map saver only

A stripped-down fork of [Mapart Helper](https://github.com/Redheris/Mapart-Helper) by Redheris
(GPL-3.0). Everything except **saving maps as PNG files** has been removed: the mapart editor,
palette generation and presets, schematic export, beams, server-side commands, the config screen.

Client-side only. Requires Minecraft 1.21.11, Fabric Loader and Fabric API.
Cloth Config and Mod Menu are **not** needed anymore.

## Commands
Images are saved to the `saved_maps` folder inside the game directory.
If a file with that name already exists, a suffix like `(1)` is added.

- `/mart` — shows the list of commands
- `/mart save hand [filename]` — saves the map in your main hand (or off hand)
- `/mart save frame [filename]` — saves the map from the item frame you are looking at
  (the frame's rotation is taken into account)
- `/mart save selection` — starts/cancels selecting an area of item frames
- `/mart save selection <filename>` — saves the selected area as one image

Without a filename, `hand` and `frame` use `New map`.

### Selecting an area
1. Run `/mart save selection`
2. Left-click one corner and right-click the opposite corner (a block or an item frame on the wall).
   The area must be flat and contain at most 300 maps. While selecting, clicks are intercepted,
   so you can't break or use anything.
3. Run `/mart save selection <filename>`

Every spot in the area must contain an item frame with a filled map.

## Changes from upstream
- Removed all features except map saving (see above)
- The selection highlight colour is no longer configurable: it is fixed to `0x9900ff`
  (`MapartHelper.SELECTION_COLOR`)
- Removed the Cloth Config / Mod Menu dependencies and the publishing setup
- Output jar is named `mapart-saver+mc1.21.11-<version>.jar`

The mod ID is still `maparthelper`, so it cannot be installed together with the original mod.

## Building
```
./gradlew build
```
The jar will be in `build/libs/`. JDK 21 is required.

## License
GPL-3.0, see [LICENSE](LICENSE). Original work © Redheris; modified (stripped down) in 2026.
