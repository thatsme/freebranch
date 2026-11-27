# FreeMind

FreeMind is a mind mapping application written in Java. This repository
continues FreeMind 1.0.1 on current Java (21) with a modernized user
interface, current libraries and additional features. The map file format
(`.mm`) stays compatible with FreeMind 1.0.

## Features

Everything FreeMind 1.0 offers (folding, notes, links, icons, clouds,
attributes, filters, styles, encrypted nodes, scripting, many export
formats), and in addition:

- **Look and feel** – FlatLaf themes (Light, Dark, IntelliJ, Darcula),
  scalable SVG icons, a map style with a color per main branch and tapered
  edges, dark canvas for dark themes. The FreeMind 1.0 appearance remains
  available (`map_style=classic`, `icon_theme=classic`).
- **Navigation** – command palette for every menu command
  (Ctrl+Shift+P), side bar with an outline of the map (Ctrl+Shift+O) and a
  search that lists all matching nodes, including folded ones
  (Ctrl+Shift+H).
- **Markdown** – export of maps or branches, import of Markdown files, and
  pasting of Markdown headings and lists as branches.
- **Images** – pasted images are stored as PNG in a folder next to the map;
  large images are shown scaled down.
- **Crash recovery** – after FreeMind was not closed normally, unsaved
  changes from automatic saves can be restored.
- **Security** – encrypted nodes use AES-256-GCM (maps encrypted with
  earlier versions still open). Scripts in maps are shown before they run;
  restricted scripts may not use files, network or other programs.

The detailed list of changes is in [history.txt](history.txt).

## Running

The `package` build (see below) produces a self-contained Windows
application: `FreeMind.exe` with its own Java runtime, no separate Java
installation needed.

Alternatively, with Java 21 or later installed, the built program in
`bin/dist` is started with `freemind.bat` (Windows) or `freemind.sh`
(Linux, macOS).

## Building

Requirements: JDK 21 or later. Apache Ant is included (`tools/`).

| Command | Result |
|---|---|
| `tools/ant.cmd dist` (Windows) or `tools/ant.sh dist` | Program in `bin/dist` |
| `tools/ant.cmd package` | `bin/package/FreeMind/FreeMind.exe` with bundled Java runtime, and `bin/package/FreeMind-<version>-windows.zip` |
| `tools/ant.cmd test` | JUnit tests; reports in `bin/reports` |

All build output goes to `bin/`.

## Project layout

| Path | Content |
|---|---|
| `freebranch/` | Application sources (controller, map model, views, modes) |
| `accessories/` | Bundled plugins (`accessories/plugins`) and export/import stylesheets (XSLT) |
| `plugins/` | Optional plugins: scripting (Groovy), SVG/PDF export, map viewer, help, collaboration |
| `lib/` | Libraries used by the application |
| `images/` | Icons and images (`images/svg`: SVG icons) |
| `tests/` | JUnit tests |
| `launchers/` | Start scripts copied into the built program |
| `tools/` | Bundled Apache Ant and helper scripts |
| `i18n/Resources_*.properties` | Translations |
| `freemind.properties` | Default preferences |

## License

FreeMind is free software under the GNU General Public License, version 2
or (at your option) any later version; see [license](license).

Bundled third-party components keep their own licenses, among them:
FlatLaf (Apache License 2.0), JSVG (MIT), Lucide icons (ISC,
`images/svg/LICENSE-lucide.txt`), Apache Groovy (Apache License 2.0),
Apache Batik and FOP (Apache License 2.0), Apache Xalan and Xerces (Apache
License 2.0).
