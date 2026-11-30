<p align="center">
  <img src="images/FreeBranchIcon-128.png" alt="FreeBranch hummingbird" width="128" height="128">
</p>

<h1 align="center">FreeBranch</h1>

<p align="center">Mind mapping for Windows and macOS, based on FreeMind</p>

<p align="center">
  <img src="doc/screenshots/brainstorming.png" alt="FreeBranch with the Brainstorming example map" width="900">
</p>

FreeBranch is a free mind mapping application written in Java. It continues
FreeMind 1.0.1 on current Java (21) with a modern user interface, map
themes, typed node properties with totals and tasks, Office and Markdown
exports, encrypted maps that can be shared and edited together on the
network, and native packages for Windows and macOS.

Maps are stored in FreeMind's `.mm` format: maps made with FreeMind 1.0
open in FreeBranch, and FreeBranch maps open in FreeMind and Freeplane.
Encrypted maps are the exception: they open only in FreeBranch.
Where FreeBranch adds something to the format (arrow link labels and
shapes, the elbow edge style), it uses the attribute names Freeplane uses.

## Contents

- [Installation](#installation)
- [Examples](#examples)
- [Map themes](#map-themes)
- [Features](#features)
- [Documentation](#documentation)
- [Building](#building)
- [Development](#development)
- [License and credits](#license-and-credits)

## Installation

| Platform | Package | Notes |
|---|---|---|
| Windows 10 and 11 (x64) | [`FreeBranch-1.0.0-windows-x64.msi`](https://github.com/thatsme/freebranch/releases/download/v1.0.0/FreeBranch-1.0.0-windows-x64.msi) | Installs FreeBranch with its own Java runtime. |
| Windows, without installing | `FreeBranch-<version>-windows.zip` | Unpack anywhere and start `FreeBranch.exe`. |
| macOS (Apple silicon) | [`FreeBranch-1.0.0-macos-arm64.dmg`](https://github.com/thatsme/freebranch/releases/download/v1.0.0/FreeBranch-1.0.0-macos-arm64.dmg) | Drag FreeBranch to Applications; `.mm` files then open with a double-click. The app is not signed by Apple, see [First start on macOS](#first-start-on-macos). |
| Linux | not packaged | Build with `tools/ant.sh dist` (JDK 21+), then start `bin/dist/freebranch.sh`. See [Building](#building). |

The packages contain their own Java runtime; no separate Java installation
is needed. Every package is built from source (see [Building](#building));
released versions are published on the
[Releases page](https://github.com/thatsme/freebranch/releases/latest).

Preferences, automatic saves and logs are kept in the `.freebranch` folder
in the user's home folder.

### First start on macOS

The macOS app is not signed with an Apple developer certificate, so macOS
blocks the first start of a downloaded copy with the message that Apple
could not verify FreeBranch:

1. Click **Done** in that message.
2. Open **System Settings > Privacy & Security**.
3. Under **Security**, click **Open Anyway** next to the line about
   FreeBranch, and confirm.

Later starts need no confirmation. An app built from source on the same Mac
is not blocked.

## Examples

Help > Examples opens four example maps. Each one has a "Try this" branch
with short steps for the features it shows.

<table>
  <tr>
    <td width="50%"><img src="doc/screenshots/brainstorming.png" alt="Brainstorming example"></td>
    <td width="50%"><img src="doc/screenshots/software-specification.png" alt="Software specification example"></td>
  </tr>
  <tr>
    <td><b>Brainstorming</b>: a café for students. Colours, fonts, bubbles, a cloud, icons for good ideas, questions and risks, and labelled connectors between ideas.</td>
    <td><b>Software specification</b>: a room booking app. Requirements with priority, status, estimate and due date as properties, estimates summed up on the branches, dependencies as connectors, acceptance criteria in notes.</td>
  </tr>
  <tr>
    <td><img src="doc/screenshots/school-study.png" alt="School study example"></td>
    <td><img src="doc/screenshots/service-ticket.png" alt="Service ticket example"></td>
  </tr>
  <tr>
    <td><b>School study</b>: photosynthesis. Key terms, a self-test with hidden answers, a revision plan with due dates in the Tasks tab, and elbow branches.</td>
    <td><b>Service ticket</b>: a boiler repair. Customer data, before and after pictures, a bill of materials, and a printable report (File > Export > Report: ticket-report) that computes amounts, labour, VAT and total.</td>
  </tr>
</table>

## Map themes

Format > Map Theme sets the look of a whole map in one step. The theme is
saved in the map; new nodes follow it, and colours, fonts and styles set on
a node keep priority.

<table>
  <tr>
    <td width="33%"><img src="doc/screenshots/theme-modern.png" alt="Modern theme"><br><b>Modern</b>: a colour per main branch, tapered edges (the default)</td>
    <td width="33%"><img src="doc/screenshots/theme-bold.png" alt="Bold theme"><br><b>Bold</b>: main branches as solid coloured bubbles</td>
    <td width="33%"><img src="doc/screenshots/theme-notebook.png" alt="Notebook theme"><br><b>Notebook</b>: paper background, serif headings</td>
  </tr>
  <tr>
    <td><img src="doc/screenshots/theme-blueprint.png" alt="Blueprint theme"><br><b>Blueprint</b>: dark blue, monospaced headings, elbow lines</td>
    <td><img src="doc/screenshots/theme-pastel.png" alt="Pastel theme"><br><b>Pastel</b>: soft bubbles</td>
    <td><img src="doc/screenshots/theme-classic.png" alt="Classic theme"><br><b>Classic</b>: FreeMind's original look</td>
  </tr>
</table>

## Features

FreeBranch keeps FreeMind's mind mapping: folding, notes, links, icons,
clouds, connectors, styles and patterns, filters, encrypted nodes, Groovy
scripting, a map viewer for places (OpenStreetMap) and spell checking. In
addition:

### Editing

- **Move nodes freely**: a node dropped on empty map space stays there,
  with its branch and the other selected nodes; dropped on another node,
  it becomes its child. Format > Reset Position restores the automatic
  layout.
- **Templates**: File > New from Template starts a map from a template
  (blank, book summary, brainstorming, decision, meeting notes, project
  plan, study notes, SWOT analysis, weekly planner); File > Save as
  Template adds the current map to the user's own templates.
- **Connectors**: right-click a node > Connect to..., then click the other
  node. Connectors can have a label (double-click the connector) and be
  drawn as a curve, a polyline or a straight line.
- **Elbow edges** (Format > Edge Styles > Elbow): horizontal, vertical,
  horizontal, with rounded corners.
- **Links between maps**: Insert > Link to Map links nodes to another open
  map; links to files are stored relative to the map.
- **Pictures**: pasted images are stored as PNG in a folder next to the map;
  large images are shown scaled down.
- **Markdown**: headings and lists pasted from Markdown become branches.

### Look and navigation

- Modern look and feel (FlatLaf): Light, Dark, IntelliJ and Darcula, with a
  dark map canvas for the dark themes.
- [Map themes](#map-themes) for the whole map.
- Scalable SVG icons in toolbar and menus; node icons in a floating
  palette.
- **Command palette** for every menu command (Help > Command Palette,
  Ctrl+Shift+P).
- **Side bar** with an outline of the map (Ctrl+Shift+O) and a search that
  lists all matching nodes, folded ones included (Ctrl+Shift+H); find and
  replace in the same panel (Ctrl+Shift+F).
- On macOS the shortcuts use Cmd (Cmd+Z, Cmd+Shift+P...), maps open from
  the Finder, and About, Preferences and Quit are in the application menu.

### Properties, tasks and reminders

- **Typed properties** on nodes: text, number, date, yes/no, choice and
  link, edited in the Properties tab of the side bar (View > Properties,
  Ctrl+Shift+E) with a calendar, check box or list as fits the type.
- **Labels on the map**: properties appear as compact labels below the
  node text.
- **Totals**: a node without its own value of a number property shows the
  sum of the values below it.
- **Property table** (View > Property table, Ctrl+Shift+T): all nodes with
  properties in one window, sortable, filterable and editable in place,
  optionally limited to the selected branch.
- **Tasks tab** (View > Tasks, Ctrl+Shift+D): nodes with a due date or a
  status, grouped into overdue, today, next 7 days and later, with a check
  box to mark them done.
- **Reminders** (Tools > Reminder, Ctrl+T): quick choices such as "in 1
  hour" or "tomorrow 9:00", a month picker and a time field.
- **Map settings**: properties of the root node named `map:...` apply to the
  whole map (for example its theme or its report) and stay out of labels,
  tables and exports.

### Export and import

- **Office documents**: Word (`.docx`) and Excel (`.xlsx`, with real number,
  date and yes/no cells), OpenOffice Writer and Impress.
- **Markdown**, HTML, PDF, SVG, PNG and JPEG images, CSV, OPML, plain text,
  LaTeX and MS Project.
- Every export keeps the node properties, formatted, with the totals.
- **Own stylesheets**: File > Export > Using XSLT lists the built-in and the
  user's stylesheets, copies a built-in one for editing and shows
  stylesheet errors with their line. A map can name its own report, which
  then appears in its Export menu.
- **Import**: Markdown files and OPML (notes and properties kept).
- The system's own Open and Save dialogs on Windows and macOS.

### Sharing and security

- **Shared maps on the local network** (Tools > Share this map on the
  network, Tools > Join a shared map): edits appear live on every copy,
  each participant's selected node is marked in their colour, and pictures
  travel with the map. A share is found on the network or joined with an
  invitation code, for example over a VPN.
- The host puts all edits in one order: when two people change the same
  node at the same moment, the change that reaches the host last is kept
  on every copy. A guest's copy that differs from the host's is replaced
  by the host's map; the replaced copy is saved first in the
  `shared-backups` folder of the `.freebranch` folder. When the connection
  is lost, the guest's copy stays open and can be saved.
- Everything sent is encrypted (AES-256-GCM, key derived from the share
  password); the password itself is never sent.
- A share listens on one network, chosen when sharing starts, and is
  joined with an invitation code. Only if the host ticks "Show this map to
  everyone on this network" are the map's title and the host's name
  announced there. Share passwords have at least 8 characters; after 5
  wrong passwords a computer is refused for a while. Messages are bound to
  their session, direction and order, so recorded traffic cannot be played
  back. Someone who records a guest joining can still try passwords
  offline, so the share password should be long.
- **Encrypted maps and nodes** use AES-256-GCM with PBKDF2-HMAC-SHA256
  (600,000 iterations). Maps encrypted with FreeMind 1.0 still open and are
  re-encrypted on the next save, after which they open only in FreeBranch
  (neither FreeMind nor Freeplane reads them). Encrypted maps can be
  shared too: they open unlocked on every copy, and the session key comes
  from both passwords.
- **Scripts in maps** are shown before they run for the first time (run
  once, always trust, cancel); a changed script is shown again. Restricted
  scripts may not use files, the network or other programs, and are
  refused before running if they try.
- **Crash recovery**: after FreeBranch was not closed normally, unsaved
  changes from the automatic saves can be restored.
- The window title shows map names only, never folder paths.

## Documentation

- **Help > Documentation** opens the manual, itself a mind map, in English
  or Italian (`doc/freebranch.mm`, `doc/freebranch_it.mm`), including a
  chapter on encryption and sharing. The other languages in `doc/` contain
  FreeMind's earlier manual.
- [history.txt](history.txt) lists every change since FreeMind 1.0.1,
  followed by FreeMind's own release notes.

## Building

Requirements: JDK 21 or later. Apache Ant is included in `tools/`.

| Command | Result |
|---|---|
| `tools/ant.cmd dist` (Windows) or `tools/ant.sh dist` | The program in `bin/dist`, started with `freebranch.bat`, `freebranchw.bat` (no console window) or `freebranch.sh` |
| `tools/ant.cmd package` | `bin/package/FreeBranch/FreeBranch.exe` with its own Java runtime, and `bin/package/FreeBranch-<version>-windows.zip` |
| `tools/ant.cmd msi` | `bin/package/FreeBranch-<version>-windows-x64.msi`; requires the WiX Toolset 5 command line `wix` with the `WixToolset.UI.wixext` extension |
| `tools/build-macos.sh` (macOS) | `bin/package/FreeBranch.app` with its own Java runtime, and `bin/package/FreeBranch-<version>-macos-<arch>.dmg` |
| `tools/ant.cmd test` or `tools/ant.sh test` | JUnit tests; reports in `bin/reports` |
| `tools/ant.cmd clean` | Deletes the build output |

All build output goes to `bin/`. The release number is set in
`freebranch/main/FreeBranch.java` (`VersionInformation`); every build
counts up the build number in `version.properties`. Both appear on the
splash screen and in Help > About.

### macOS

1. Install JDK 21 or later, for example `brew install --cask temurin@21`.
2. Run `tools/build-macos.sh`. It picks a JDK 21 or later with
   `/usr/libexec/java_home` (or uses `JAVA_HOME`) and runs the Ant target
   `package_macos`.
3. Run `tools/smoke-macos.sh` to test the result: it mounts the newest
   disk image in `bin/package` (or the one given as argument), starts the
   app with a temporary home folder and checks that the bundle is complete
   and its signature verifies, that the main window appears, that maps
   opened at launch and while running are loaded, that Quit ends the
   program and that the log has no `SEVERE` entries. It needs a logged-in
   desktop session; `SMOKE_KEEP=1` keeps the temporary folder with the
   log.

The app is built for the processor of the Mac it is built on: `arm64` on
Apple silicon, `x64` on Intel.

## Development

- `tools/smoke.ps1` (Windows) starts the built program with a temporary
  home folder, optionally opens a map, and saves a screenshot of the
  window to `bin/`.
- `freebranch_actions.xsd` describes the XML of undo actions (also
  exchanged in shared maps), patterns, menus, plugin descriptions and
  stored window state. Every build generates their classes and
  `binding.xml` from it into `bin/generated`;
  `freebranch.common.XmlBinding` reads and writes the XML with
  `binding.xml`. `XmlBindingTests` compares the XML with
  `tests/freebranch/xml_binding_golden.txt`, so that stored preferences,
  pattern files and shared maps stay compatible. For a new element the
  test fails once and prints the golden lines of its samples; once
  checked, they are appended to that file.
- The application icon and splash screen are drawn as SVG in
  `images/branding/`; `java -cp lib/jsvg-2.2.0.jar tools/RenderBranding.java`
  renders the PNG, ICO and ICNS files from them.
- `freemind.xsd` describes the map file format, which stays FreeMind's.

| Path | Content |
|---|---|
| `freebranch/` | Application sources: controller, map model, views, modes |
| `accessories/` | Bundled plugins (`accessories/plugins`) and export stylesheets (XSLT) |
| `plugins/` | Optional plugins: scripting (Groovy), SVG and PDF export, map viewer, shared maps |
| `lib/` | Libraries |
| `images/` | Icons and images (`images/svg`: SVG icons, `images/branding`: icon and splash sources) |
| `i18n/` | Translations (`Resources_<language>.properties`) and spell checker dictionaries |
| `doc/` | Manuals, example maps (`doc/examples`) and screenshots (`doc/screenshots`) |
| `packaging/` | Windows Installer and macOS packaging files |
| `launchers/` | Start scripts copied into the built program |
| `tests/` | JUnit tests |
| `tools/` | Bundled Apache Ant, build and test scripts |
| `freebranch.properties` | Default preferences |

## License and credits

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
