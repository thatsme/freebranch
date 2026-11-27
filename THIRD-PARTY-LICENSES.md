# Third-party components

FreeBranch includes the following components. Each is distributed under its
own license; where a component's archive contains its license or notice
file (`META-INF/LICENSE`, `META-INF/NOTICE`, `license/`), that file is part
of the distribution as well.

## Program libraries (`lib/`)

| Component | Version | File | License |
|---|---|---|---|
| FlatLaf, FlatLaf Extras (FormDev Software) | 3.8 | `flatlaf-3.8.jar`, `flatlaf-extras-3.8.jar` | Apache License 2.0 |
| JSVG (Jannis Weis) | 2.2.0 | `jsvg-2.2.0.jar` | MIT License |
| SimplyHTML (Ulrich Hilger, LightDev) | – | `SimplyHTML/SimplyHTML.jar` | GNU GPL, version 2 |
| GNU Regexp (Wes Biggs) | 1.1.4 | `SimplyHTML/gnu-regexp-1.1.4.jar` | GNU LGPL |
| JOrtho (i-net software) | – | `jortho.jar` | GNU GPL, version 2 or later |
| JGoodies Forms (Karsten Lentzsch) | 1.0.5 | `forms-1.0.5.jar` | BSD License |
| JiBX runtime (Dennis M. Sosnoski) | 1.2.4 | `jibx/jibx-run.jar` | BSD License |
| XPP3 / MXP1 (Indiana University Extreme! Lab) | – | `jibx/xpp3.jar` | Indiana University Extreme! Lab Software License 1.1.1 |
| Apache Xalan-J, serializer | 2.7.1 | `xalan.jar`, `serializer.jar` | Apache License 2.0 |
| Apache Xerces2 | 2.9.0 | `xercesImpl.jar` | Apache License 2.0 |
| Apache XML Commons External | 1.3.04 | `xml-apis.jar` | Apache License 2.0; W3C Software License (DOM); SAX is in the public domain |

`lib/bindings.jar` contains classes generated from FreeBranch's own
`freemind_actions.xsd` and is part of FreeBranch.

XPP3 attribution, as required by its license:

> This product includes software developed by the Indiana University
> Extreme! Lab (http://www.extreme.indiana.edu/).

## Plugins (`plugins/`)

| Component | Version | File | License |
|---|---|---|---|
| Apache Groovy | 5.1.3 | `script/groovy-5.1.3.jar` | Apache License 2.0 (bundled ANTLR 4 and ASM: BSD License) |
| Apache Batik | 1.7 | `svg/batik-*.jar` | Apache License 2.0 |
| Apache FOP PDF transcoder | 1.0beta2 | `svg/pdf-transcoder.jar` | Apache License 2.0 (bundled Commons IO and Commons Logging: Apache License 2.0) |
| Mozilla Rhino | 1.6 | `svg/js.jar` | Mozilla Public License 1.1 / GNU GPL, version 2 (dual license) |
| Apache Xerces2 | 2.5.0 | `svg/xerces_2_5_0.jar` | Apache License 2.0 |
| Apache XML Commons External | 1.3.04 | `svg/xml-apis.jar`, `svg/xml-apis-ext.jar` | Apache License 2.0; W3C Software License (DOM, SAC) |
| JMapViewer (OpenStreetMap / JOSM project) | 2013 | `map/JMapViewer.jar` | GNU GPL, version 2 or later |
| JavaHelp (Sun Microsystems) | 2.0_01 | `help/jhall.jar` | See note below |

JavaHelp was released as open source by Sun Microsystems under the GNU GPL,
version 2, with the Classpath Exception.

## Images, data and stylesheets

| Component | Location | License |
|---|---|---|
| Lucide icons | `images/svg/` (inside `freebranch.jar`) | ISC License, see `images/svg/LICENSE-lucide.txt` |
| Spell checker dictionaries (JOrtho project, built from Wiktionary data) | `i18n/spelling/` (inside `freebranch.jar`) | Creative Commons Attribution-ShareAlike (Wiktionary content) |
| HTML export stylesheet (Markus Brueckner) | `accessories/freemind2html.xsl` | BSD License without advertising clause |
| MIT license text from the FreeMind distribution | `accessories/LICENSE.MIT` | MIT License |

Map tiles and place search in the map viewer come from OpenStreetMap
(© OpenStreetMap contributors, data under the Open Database License,
https://www.openstreetmap.org/copyright). The attribution is shown on the
map.

## Build tools in the repository (not part of the distributed program)

| Component | Location | License |
|---|---|---|
| Apache Ant | `tools/ant/` | Apache License 2.0 |
| JUnit 3.8 | `lib/junit.jar` | Common Public License 1.0 |
| JiBX binding compiler, Apache BCEL | `lib/jibx/jibx-bind.jar`, `jibx-extras.jar`, `bcel.jar` | BSD License; Apache License 2.0 |
| JarBundler | `lib/jarbundler-2.0.0.jar` | Apache License 2.0 |
| AppBundler (Oracle) | `lib/appbundler-1.0.jar` | GNU GPL, version 2, with the Classpath Exception |
| HotEqn (LaTeX plugin, not built by default) | `plugins/latex/HotEqn.jar` | GNU GPL, version 3 |
