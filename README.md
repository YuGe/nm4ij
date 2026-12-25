# NM4IJ

Language support for NONMEM control streams (`.ctl`, `.mod`) in IntelliJ IDEA, PyCharm and other
IntelliJ-based IDEs (2026.3 and later).

## Features

- Syntax highlighting of records, options, reserved data items, `THETA`/`ETA`/`EPS`, functions and comments (colors
  configurable in *Settings | Editor | Color Scheme | Nonmem*)
- Code completion: record names after `$`, record options and their values, `THETA(n)`/`ETA(n)`/`EPS(n)`
  labelled with the comments of their initial estimates, `COM(n)`, model variables and `$INPUT` items
- Reformat Code: indentation of `IF`/`DOWHILE` blocks, alignment of continued record lines and of trailing comments,
  spaces around
  operators (*Settings | Editor | Code Style | Nonmem*)
- Inspections: unknown or misspelled options with a quick fix (`MAXEVL` → `MAXEVALS`), `THETA(n)`/`ETA(n)`/`EPS(n)`/
  `COM(n)`
  beyond what `$THETA`/`$OMEGA`/`$SIGMA`/`COMRES` define (per `$PROBLEM`), unused parameters
- Quick documentation (Ctrl+Q or hover) of `THETA(n)`/`ETA(n)`/`EPS(n)` with label (the comment after the initial
  estimate), initial estimate, bounds and FIX
- Abbreviated code: `IF`/`ELSE IF`/`ENDIF`, `DOWHILE`, `CALL`, `EXIT`, `&` continuation lines, verbatim code,
  lower case and abbreviated record names
- Navigation: Ctrl+click on `THETA(n)`/`ETA(n)`/`EPS(n)` goes to the initial estimate, on a variable to its `$INPUT`
  item, `$ABBR DECLARE` or first assignment (also from `$TABLE` and `IGNORE=(...)`); Structure view of problems,
  records and parameters; folding of records, `IF`/`DOWHILE` blocks and comment blocks
- Live templates (*Settings | Editor | Live Templates | NONMEM*): `ifthen`, `ifelse`, `dowhile`, `iiv`, `covpow`,
  `errprop`, `errcomb` in abbreviated code; `est`, `saem`, `cov`, `sdtab`, `patab`, `adv1`, `adv2`, `adv4` anywhere
- Warnings for undefined `$TABLE` items
- Comment with Line Comment (`;`), brace matching

## Installation

- From JetBrains Marketplace: *Settings | Plugins | Marketplace*, search for **Nonmem**.
- From a file: *Settings | Plugins | ⚙ | Install Plugin from Disk…* and select `nm4ij-<version>.zip`.

The plugin can be installed and uninstalled without restarting the IDE. Installing a new version over an
installed one requires a restart; to avoid it, uninstall the old version first.

If `.mod` files still open as plain text, remove `*.mod` from the other file type it is assigned to in *Settings |
Editor | File Types*.

## Development

```bash
./gradlew test          # parser, completion, formatter and inspection tests
./gradlew runIde        # IDE with the plugin; ./gradlew prepareSandbox_runIde reloads it without restart
./gradlew buildPlugin   # build/distributions/nm4ij-<version>.zip
./gradlew verifyPlugin  # Plugin Verifier against the recommended IDEs
```

The parser and lexer in `src/main/gen` are not under version control. They are generated before compiling
from `src/main/java/me/yuge/nonmem/parser/Nonmem.bnf` (Grammar-Kit) and `_NonmemLexer.flex` (JFlex, with
`idea-flex.skeleton`) by the `generateParser` and `generateLexer` tasks; the Grammar-Kit IDE plugin produces
the same files.

Parsing tests compare the PSI tree of each `src/test/testData/*.ctl` with the `.txt` file next to it. After an
intended change of the tree, delete the `.txt` file and run the test twice to recreate it.

## Publishing

`./gradlew publishPlugin` uploads the plugin to JetBrains Marketplace. It reads its credentials from
environment variables:

| Variable        | Purpose                                      |
|-----------------|----------------------------------------------|
| `PUBLISH_TOKEN` | Marketplace personal access token (required) |

The very first version has to be uploaded manually on <https://plugins.jetbrains.com/plugin/add>.

---

NONMEM® is a registered trademark of ICON plc. This plugin is not affiliated with or endorsed by ICON.