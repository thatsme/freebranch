<p align="center">
  <img src="images/FreeBranchIcon-128.png" alt="FreeBranch hummingbird" width="128" height="128">
</p>

<h1 align="center">FreeBranch</h1>

<p align="center">Mind mapping in Java, based on FreeMind</p>

FreeBranch is a mind mapping application written in Java. It continues
FreeMind 1.0.1 on current Java (21) with a modernized user interface,
current libraries and additional features. The map file format (`.mm`)
stays compatible with FreeMind 1.0.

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
- **Shared maps** – a map can be shared on the local network and edited
  together; pictures travel with the map.
- **Crash recovery** – after FreeBranch was not closed normally, unsaved
  changes from automatic saves can be restored.
- **Security** – encrypted nodes use AES-256-GCM (maps encrypted with
  earlier versions still open). Scripts in maps are shown before they run;
  restricted scripts may not use files, network or other programs.

The detailed list of changes is in [history.txt](history.txt).

## Running

The `package` build (see below) produces a self-contained Windows
application: `FreeBranch.exe` with its own Java runtime, no separate Java
installation needed.

Alternatively, with Java 21 or later installed, the built program in
`bin/dist` is started with `freebranch.bat` (Windows; `freebranchw.bat`
without a console window) or `freebranch.sh` (Linux, macOS).

Preferences, automatic saves and logs are kept in the `.freemind` folder
in the user's home directory, the same folder FreeMind uses.

## Building

Requirements: JDK 21 or later. Apache Ant is included (`tools/`).

| Command | Result |
|---|---|
| `tools/ant.cmd dist` (Windows) or `tools/ant.sh dist` | Program in `bin/dist` |
| `tools/ant.cmd package` | `bin/package/FreeBranch/FreeBranch.exe` with bundled Java runtime, and `bin/package/FreeBranch-<version>-windows.zip` |
| `tools/ant.cmd msi` | `bin/package/FreeBranch-<version>-windows-x64.msi`, a Windows Installer package of the application (requires the WiX Toolset 5 command line `wix` with the `WixToolset.UI.wixext` extension) |
| `tools/ant.cmd test` | JUnit tests; reports in `bin/reports` |
| `tools/build-macos.sh` (macOS only) | `bin/package/FreeBranch.app` with bundled Java runtime, and `bin/package/FreeBranch-<version>-macos-<arch>.dmg` |
| `tools/smoke-macos.sh` (macOS only) | Smoke test of the built disk image (see below) |

All build output goes to `bin/`.

### Building on macOS

1. Install JDK 21 or later, for example `brew install --cask temurin@21`.
2. Run `tools/build-macos.sh`. It picks a JDK 21 or later with
   `/usr/libexec/java_home` (or uses `JAVA_HOME` if set) and runs the Ant
   target `package_macos`.
3. Run `tools/smoke-macos.sh` to test the result. It mounts the newest
   disk image in `bin/package` (or the one given as argument), copies
   FreeBranch.app out of it and starts it with a temporary home folder,
   so the preferences in `~/.freemind` are not touched. It checks that
   the bundle is complete and its signature verifies, that the main
   window appears, that maps opened at launch and while running are
   loaded, that Quit ends the program and that the log has no `SEVERE`
   entries. It needs a logged-in desktop session and runs in about ten
   seconds; `SMOKE_KEEP=1` keeps the temporary folder with the log.
4. Open `bin/package/FreeBranch.app`, or the `.dmg` and drag FreeBranch to
   Applications.

The app is built for the Mac it is built on: Apple silicon gives an
`arm64` app, an Intel Mac an `x64` one. It is not signed or notarized, so
a copy downloaded from elsewhere has to be opened once with right-click >
Open. To only run the program without packaging it, use
`tools/ant.sh dist` and `bin/dist/freebranch.sh`.

`freemind_actions.xsd` describes the XML of undo actions (also exchanged
in shared maps), patterns, menus, plugin descriptions and stored window
state. The build generates their classes and `binding.xml` from it into
`bin/generated` whenever the schema changes (Ant target `gen`, run by
every build); `freebranch.common.XmlBinding` reads `binding.xml` to write
and read the XML. A new element in the schema is available after the next
build. `XmlBindingTests` checks the XML against
`tests/freebranch/xml_binding_golden.txt`, the output of the JiBX binding
used up to version 1.0.0, so that stored preferences, pattern files and
shared maps stay compatible. For a new element the test fails once and
prints the golden lines of its samples; after checking them, they are
appended to that file, which fixes the element's XML from then on.

The application icon and splash screen are drawn as SVG in
`images/branding/`. `java -cp lib/jsvg-2.2.0.jar tools/RenderBranding.java`
renders them into the PNG, ICO and ICNS files used by the program.

## Project layout

| Path | Content |
|---|---|
| `freebranch/` | Application sources (controller, map model, views, modes) |
| `accessories/` | Bundled plugins (`accessories/plugins`) and export/import stylesheets (XSLT) |
| `plugins/` | Optional plugins: scripting (Groovy), SVG/PDF export, map viewer, help, collaboration |
| `lib/` | Libraries used by the application |
| `images/` | Icons and images (`images/svg`: SVG icons, `images/branding`: icon and splash sources) |
| `i18n/` | Translations (`Resources_<language>.properties`) and spell checker dictionaries (`i18n/spelling`) |
| `tests/` | JUnit tests |
| `launchers/` | Start scripts copied into the built program |
| `tools/` | Bundled Apache Ant and helper scripts |
| `freemind.properties` | Default preferences |

## License

FreeBranch is free software under the GNU General Public License, version
2 or (at your option) any later version; see [license](license).

FreeBranch is based on FreeMind, Copyright © 2000-2013 Joerg Mueller,
Daniel Polansky, Christian Foltin, Dimitry Polivaev and others.

Bundled third-party components keep their own licenses, among them:
FlatLaf (Apache License 2.0), JSVG (MIT), Lucide icons (ISC,
`images/svg/LICENSE-lucide.txt`), Apache Groovy (Apache License 2.0),
Apache Batik and FOP (Apache License 2.0), Apache Xalan and Xerces (Apache
License 2.0), JOrtho (GPL). The complete list is in
[THIRD-PARTY-LICENSES.md](THIRD-PARTY-LICENSES.md).

The map viewer shows map tiles from OpenStreetMap,
© OpenStreetMap contributors.
