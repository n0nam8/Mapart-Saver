<p align="center">
  <img src="src/main/resources/assets/maparthelper/icon.png" width="120">
</p>

<h1 align="center">Mapart Saver</h1>

<p align="center">
  <a href="https://github.com/n0nam8/Mapart-Saver/releases/"><img src="https://img.shields.io/github/release/n0nam8/Mapart-Saver" alt="Release"/></a>
  <a href="#supported-versions"><img src="https://img.shields.io/badge/minecraft-1.21.8%20%7C%201.21.11%20%7C%2026.1%20%7C%2026.2%20%7C%2026.3-green.svg" alt="Minecraft"/></a>
  <a href="https://github.com/n0nam8/Mapart-Saver/releases/"><img src="https://img.shields.io/github/downloads/n0nam8/Mapart-Saver/total.svg" alt="GitHub All Releases"/></a>
  <a href="https://github.com/n0nam8/Mapart-Saver/issues/"><img src="https://img.shields.io/badge/contributions-welcome-green.svg?style=flat" alt="Contributions welcome"/></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/n0nam8/Mapart-Saver"></a>
</p>

A stripped-down fork of [Mapart Helper](https://github.com/Redheris/Mapart-Helper) by Redheris.
Everything except **saving maps as PNG files** has been removed: the mapart editor, palette generation and presets, schematic export, beams, server-side commands, the config screen.

Client-side only. Requires Fabric Loader and Fabric API.
YACL and Mod Menu are **not** needed anymore.

## Supported versions
Minecraft 1.21.8, 1.21.11, 26.1 (the same jar works on 26.1.1 and 26.1.2), 26.2 and 26.3.
Every release has one jar per version: `Mapart-Saver-<version>-<minecraft version>.jar`

## Commands
Images are saved to the `saved_maps` folder inside the game directory.
If a file with that name already exists, a suffix like `(1)` is added.

- `/mart` — shows the list of commands
- `/mart hand [filename]` — saves the map in your main hand (or off hand)
- `/mart frame [filename]` — saves the map from the item frame you are looking at
  (the frame's rotation is taken into account)
- `/mart select` — starts/cancels selecting an area of item frames
- `/mart select <filename> [transp|black]` — saves the selected area as one image
- `/mart wall` — selects the whole wall of maps you are looking at
- `/mart wall <filename> [transp|black]` — saves the wall you are looking at
  (if you are not looking at a map, the area that is already selected is saved)

Without a filename, `hand` and `frame` use `New map`.
Characters that file names can't contain (`\ / : * ? " < > |`) are replaced with `_`,
and the name is shortened if it is very long. The name of the saved file is shown in the chat.
The filename always goes before `transp`/`black`: `/mart wall transp` saves a file named "transp".
Names with spaces have to be quoted: `/mart wall "my wall" black`.

### Selecting an area
1. Run `/mart select`
2. Left-click one corner and right-click the opposite corner (a block or an item frame on the wall).
   The area must be flat and contain at most 2048 maps. While selecting, clicks are intercepted,
   so you can't break or use anything.
3. Run `/mart select <filename>`

### Selecting a wall
Look at any map in an item frame and run `/mart wall`. The wall is the maps that hang in the same plane,
face the same way and are connected to that map through side-adjacent maps (diagonals don't count).
The area is the smallest rectangle that contains all of them, and the same limit of 2048 maps applies.
Every map inside the rectangle is saved, even if it is not connected to the wall.
The mod prints the size of the area and how many maps were found in it. Only item frames that the game
has loaded can be found, so stand where the whole wall is within the render distance (a wall that is
partly out of it is cut off, and the numbers will not show it).
Then save it with `/mart wall <filename>` or `/mart select <filename>`.

### Empty places
By default every place of the area must contain an item frame with a filled map,
otherwise nothing is saved. Add one of the words after the filename to save anyway:

- `transp` — empty places are fully transparent
- `black` — empty places are opaque black (`#000000`)

An empty place is a place without an item frame, with an empty frame or with a non-map item.
The mod prints how many places were filled.

### Invalid maps
If the data of some maps in the area has not reached the client, nothing is saved. Those item frames are
outlined with red particles and the chat says how many there are. Wait a bit and run the command again.
The outline disappears when the maps become valid, after a successful save, when the selection is reset,
or after a minute (at most 64 frames are outlined).

### Chat messages
All messages of the mod go to the chat (nothing is shown above the hotbar), so they can be read later.
They start with the `[Mapart Saver]` tag. Red is an error, green is a success, blue is information;
the gray indented lines are hints. One event is one message. Messages that clicks can repeat
(such as "selection isn't flat") are not shown again for a few seconds.

## Changes from upstream
- Removed all features except map saving (see above)
- The selection highlight colour is no longer configurable: it is fixed to the old default `0x9900ff`
  (`MapartHelper.SELECTION_COLOR`)
- Removed the YACL / Mod Menu dependencies and the publishing setup (jars are published by GitHub Actions)
- Commands have no `save` word: `/mart hand`, `/mart frame`, `/mart select`, `/mart wall`
- New: `/mart wall`, the `transp` / `black` options and saving areas with empty places.
  The frames of an area are placed by their position, so an empty place never shifts the other maps
- The largest area is 2048 maps (1500 in the original)
- All messages are in the chat, with a tag and colours; invalid maps are outlined with red particles
- The license is GPL-3.0 (LGPL-3.0 in the original)

The mod ID is still `maparthelper`, so it cannot be installed together with the original mod.

## Building
```
./gradlew buildAndCollect
```
Builds all the versions (the build uses [Stonecutter](https://stonecutter.kikugie.dev/)).
The jars will be in `build/libs/<mod version>/`. JDK 25 is required.
The mod version is `local` for a local build, `snapshot` for a Dev Build and the version from the tag for
a release, so a local build gives `build/libs/local/Mapart-Saver-local-<minecraft version>.jar`.

- Every push to `main` is built by GitHub Actions and published as the **Dev Build** pre-release
  (tag `snapshot`, version `snapshot`). It is replaced by each new build and removed when a release is made.
- A release is made by pushing a tag, e.g. `git tag 1.2 && git push origin 1.2`
  (`v1.2` works too). The version is taken from the tag. The release notes are written by hand
  on the release page.

## License
GPL-3.0, see [LICENSE](LICENSE). Original work © Redheris (LGPL-3.0); modified (stripped down) in 2026.
