<p align="center">
  <img src="src/main/resources/assets/maparthelper/icon.png" width="120">
</p>

<h1 align="center">Mapart Saver</h1>

<p align="center">
  <a href="https://github.com/n0nam8/Mapart-Saver/releases/"><img src="https://img.shields.io/github/release/n0nam8/Mapart-Saver.svg" alt="Release"/></a>
  <a href="#Baritone"><img src="https://img.shields.io/badge/MC-1.21.11-brightgreen.svg" alt="Minecraft"/></a>
  <a href="https://github.com/n0nam8/Mapart-Saver/releases/"><img src="https://img.shields.io/github/downloads/n0nam8/Mapart-Saver/total.svg" alt="GitHub All Releases"/></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/n0nam8/Mapart-Saver?logo=gnu"></a>
</p>

A stripped-down fork of [Mapart Helper](https://github.com/Redheris/Mapart-Helper) by Redheris
(GPL-3.0). Everything except **saving maps as PNG files** has been removed: the mapart editor,
palette generation and presets, schematic export, beams, server-side commands, the config screen.

Client-side only. Requires Minecraft 1.21.11, Fabric Loader and Fabric API.
Cloth Config and Mod Menu are **not** needed anymore.

## Commands
Images are saved to the `saved_maps` folder inside the game directory.
If a file with that name already exists, a suffix like `(1)` is added.

- `/mart` — shows the list of commands
- `/mart hand [filename]` — saves the map in your main hand (or off hand)
- `/mart frame [filename]` — saves the map from the item frame you are looking at
  (the frame's rotation is taken into account)
- `/mart selection` — starts/cancels selecting an area of item frames
- `/mart selection <filename> [transp|black]` — saves the selected area as one image
- `/mart wall` — selects the whole wall of maps you are looking at
- `/mart wall <filename> [transp|black]` — saves the wall you are looking at
  (if you are not looking at a map, the area that is already selected is saved)

Without a filename, `hand` and `frame` use `New map`.
The filename always goes before `transp`/`black`: `/mart wall transp` saves a file named "transp".
Names with spaces have to be quoted: `/mart wall "my wall" black`.

### Selecting an area
1. Run `/mart selection`
2. Left-click one corner and right-click the opposite corner (a block or an item frame on the wall).
   The area must be flat and contain at most 1024 maps. While selecting, clicks are intercepted,
   so you can't break or use anything.
3. Run `/mart selection <filename>`

### Selecting a wall
Look at any map in an item frame and run `/mart wall`. The wall is the maps that hang in the same plane,
face the same way and are connected to that map through side-adjacent maps (diagonals don't count).
The area is the smallest rectangle that contains all of them, and the same limit of 1024 maps applies.
The mod prints how many maps were found, so a wall that is partly out of the render distance
can be noticed. Then save it with `/mart wall <filename>` or `/mart selection <filename>`.

### Empty places
By default every place of the area must contain an item frame with a filled map,
otherwise nothing is saved. Add one of the words after the filename to save anyway:

- `transp` — empty places are fully transparent
- `black` — empty places are opaque black (`#000000`)

An empty place is a place without an item frame, with an empty frame or with a non-map item.
The mod prints how many places were filled.

## Changes from upstream
- Removed all features except map saving (see above)
- The selection highlight colour is no longer configurable: it is fixed to `0x9900ff`
  (`MapartHelper.SELECTION_COLOR`)
- Removed the Cloth Config / Mod Menu dependencies and the publishing setup
- Output jar is named `mapart-saver-1.21.11-<version>.jar`
- Commands have no `save` word: `/mart hand`, `/mart frame`, `/mart selection`, `/mart wall`

The mod ID is still `maparthelper`, so it cannot be installed together with the original mod.

## Building
```
./gradlew build
```
The jar will be in `build/libs/`. JDK 21 is required.

Every push to `main` is built automatically and published as the **Dev build** pre-release
(tag `dev`, it is replaced by each new build).

## License
GPL-3.0, see [LICENSE](LICENSE). Original work © Redheris; modified (stripped down) in 2026.
