# NM4IJ

Language support for NONMEM control streams (`.ctl`, `.mod`) in IntelliJ IDEA, PyCharm and other
IntelliJ-based IDEs (2026.3 and later).

## Features

- Syntax highlighting of records, options, reserved data items, `THETA`/`ETA`/`EPS`, functions and comments
  (colors configurable in *Settings | Editor | Color Scheme | Nonmem*)
- Code completion: record names after `$`, record options and their values, `THETA(n)`/`ETA(n)`/`EPS(n)`
  labelled with the comments of their initial estimates, `COM(n)`, model variables and `$INPUT` items
- Reformat Code: indentation of `IF`/`DOWHILE` blocks, alignment of continued record lines, spaces around
  operators (*Settings | Editor | Code Style | Nonmem*)
- Inspection for unknown or misspelled options, e.g. `$EST MAXEVL=9999`
- Abbreviated code: `IF`/`ELSE IF`/`ENDIF`, `DOWHILE`, `CALL`, `EXIT`, `&` continuation lines, verbatim code,
  lower case and abbreviated record names
- Comment with Line Comment (`;`), brace matching

## Installation

- From JetBrains Marketplace: *Settings | Plugins | Marketplace*, search for **Nonmem**.
- From a file: *Settings | Plugins | ⚙ | Install Plugin from Disk…* and select `nm4ij-<version>.zip`.

The plugin can be installed and uninstalled without restarting the IDE. Installing a new version over an
installed one requires a restart; to avoid it, uninstall the old version first.

If `.mod` files still open as plain text, remove `*.mod` from the other file type it is assigned to in
*Settings | Editor | File Types*.

## Development

```bash
./gradlew test          # parser, completion, formatter and inspection tests
./gradlew runIde        # IDE with the plugin; ./gradlew prepareSandbox_runIde reloads it without restart
./gradlew buildPlugin   # build/distributions/nm4ij-<version>.zip
./gradlew verifyPlugin  # Plugin Verifier against the recommended IDEs
```

The parser (`src/main/gen`) is generated and committed. After changing
`src/main/java/me/yuge/nonmem/parser/Nonmem.bnf` or `_NonmemLexer.flex`, regenerate it with Grammar-Kit
(*Generate Parser Code* / *Run JFlex Generator*, using `idea-flex.skeleton` and `jflex-1.10.17.jar`).

## Publishing

`./gradlew publishPlugin` uploads the plugin to JetBrains Marketplace. It reads its credentials from
environment variables:

| Variable | Purpose |
|---|---|
| `PUBLISH_TOKEN` | Marketplace personal access token (required) |
| `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, `PRIVATE_KEY_PASSWORD` | Plugin signing (optional) |

The very first version has to be uploaded manually on <https://plugins.jetbrains.com/plugin/add>.

---

NONMEM® is a registered trademark of ICON plc. This plugin is not affiliated with or endorsed by ICON.
