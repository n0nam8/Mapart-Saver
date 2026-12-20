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

A client-side Fabric mod that saves Minecraft maps as PNG images: a map from your hand, from an item frame,
or a whole wall of maps as one picture.

## Supported versions
Minecraft 1.21.8, 1.21.11, 26.1 (also 26.1.1 and 26.1.2), 26.2 and 26.3.
Requires Fabric Loader and Fabric API. It has the same mod ID as Mapart Helper, so the two can't be installed together.

## Commands
Images are saved to the `saved_maps` folder in the game directory. If the name is taken, a suffix like `(1)` is added.
Without a name the file is called `New map`.

- `/mart` — lists the commands
- `/mart hand [name]` — saves the map in your hand
- `/mart frame [name]` — saves the map from the item frame you are looking at (its rotation is applied)
- `/mart wall` — selects the wall of maps you are looking at; run it again to save the wall
- `/mart wall <name> [transp|black]` — selects and saves the wall (if you are not looking at a map, saves the current selection)
- `/mart select` — starts/cancels selecting an area by hand: left-click one corner and right-click
  the opposite one (a block or an item frame)
- `/mart select <name> [transp|black]` — saves the selected area

The name goes before `transp`/`black`. A name with spaces needs quotes: `/mart wall "my wall" black`.
Characters that file names can't contain are replaced with `_`.

## Walls and areas
- A wall is the maps in item frames that hang in one plane, face the same way and touch by their sides.
  The area is the smallest rectangle around them, and every map inside it is saved.
- An area must be flat and contain at most 2048 maps.
  While you select by hand, clicks are intercepted, so you can't break or use anything.
- `/mart wall` without a name resets the selection if you are not looking at a map.
- Only item frames the game has loaded can be found: stand where the whole wall is within the render distance.

**Empty places.** By default every place of the area must hold a map, otherwise nothing is saved.
`transp` fills the places without a map with transparent pixels, `black` with opaque black.

**Invalid maps.** If the data of some maps hasn't reached the client, nothing is saved and those item frames
are outlined with red particles. Wait a bit and try again.

## Building
`./gradlew buildAndCollect` (JDK 25) builds every version with [Stonecutter](https://stonecutter.kikugie.dev/)
into `build/libs/<version>/Mapart-Saver-<version>-<minecraft version>.jar`.

The version is `local` for a local build. GitHub Actions publishes every push to `main` as the **Dev Build**
pre-release (`snapshot`), and pushing a tag such as `1.2` makes a release with that version.

## License
GPL-3.0, see [LICENSE](LICENSE). Based on [Mapart Helper](https://github.com/Redheris/Mapart-Helper)
by Redheris (LGPL-3.0).
