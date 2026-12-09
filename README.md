# jbx

[JBang](https://github.com/jbangdev/jbang) as one executable that installs and updates itself. An **unofficial experiment and example**, not part of the JBang project: please report jbx problems [here](https://github.com/jarrunner/jbx/issues), not to JBang.

## Try it on Windows x64

    curl.exe -fLo jbx.exe https://github.com/jarrunner/jbx/releases/latest/download/jbx.exe
    .\jbx.exe -c "System.out.println(6*7)"

`jbx.exe` is about 650 KB. The first run downloads the native library (about 30 MB zipped), once. jbx.exe is not code-signed yet, so Windows may warn before the first run, especially when the file came through a browser (SmartScreen: "More info", then "Run anyway"); `SHA256SUMS` in the release lets you check it. To keep it:

    .\jbx.exe install

`jbx` then works like `jbang` (`jbx hello.java`, `jbx init`, `jbx jdk list`, ...). `jbx update` updates jbx, and `jbx uninstall` removes what `install` made. It uses the same `~/.jbang` folder as JBang.

## Try it on Windows on ARM

    curl.exe -fLo jbx.exe https://github.com/jarrunner/jbx/releases/latest/download/jbx-windows-arm64.exe
    .\jbx.exe install

There is no native library for ARM64, so jbx runs JBang's **jar** on a JVM (without Java 25 it downloads a JDK). It is tested on a GitHub Windows ARM runner. `jbx-windows-x86_64.exe` is the same file as `jbx.exe`.

## Try it on macOS

    curl -fLo /tmp/jbx https://github.com/jarrunner/jbx/releases/latest/download/jbx
    chmod +x /tmp/jbx && /tmp/jbx install

Then `~/.local/bin/jbx`. On macOS jbx runs JBang's **jar** on a JVM (without Java 25 it asks once, then downloads a JDK): there is no native library yet. It is tested on a GitHub Apple silicon runner only.

## Try it on Linux (x64 or arm64)

    curl -fLo /tmp/jbx https://github.com/jarrunner/jbx/releases/latest/download/jbx-linux-$(uname -m)
    chmod +x /tmp/jbx && /tmp/jbx install

As on macOS, jbx runs JBang's jar on a JVM here and asks once before downloading a JDK. Needs glibc. Tested on GitHub's Ubuntu 24.04 runners.

## How it works

- `jbx.exe` is [jr](https://github.com/jarrunner/jr), a small native launcher, with its configuration baked in.
- jr downloads a GraalVM `native-image --shared` build of JBang, checks it, and runs it inside its own process. JBang needs no JVM to start.
- JBang prints the `java` command for your script and exits with code 255, and `jbang.cmd` runs it. jbx does that job itself and starts `java` directly, without `cmd` or a temporary file.
- On macOS and Linux the same jr runs JBang's jar on a JVM instead, which is also how a platform without a native library is served. Every binary is jr 1.7.0, built by [jr-maven-plugin](https://github.com/jarrunner/jr-maven-plugin) 1.10.0 from one `mvn package`.

## Where things go

- The native library: `%USERPROFILE%\.jr\cache\native\<sha256>\`, one folder per version, named by the SHA-256 of the download, which jr checks before unpacking. At every start jr checks the library again (CRC32) before loading it.
- JBang's jar (macOS, Linux, or `-Xjr:runtime=jvm`): `~/.jr/cache/jars/<sha256>/`, checked the same way.
- A JDK: in `~/.jbang/cache/jdks/`, the folder JBang itself uses, so jbx and JBang share them. JBang's own downloads for your scripts work as in JBang; the JDK that jr fetches to run JBang's jar (Java 25) is asked about once first.
- `jbx install`: `%LOCALAPPDATA%\Programs\jbx\jbx.exe` on the user PATH (Windows), `~/.local/bin/jbx` elsewhere. `jbx update` has jr replace that file after checking the new version's SHA-256 (tested on Windows and macOS).

## Measured

One Windows 11 machine, one tiny script already built, median of 12 runs, JBang 0.145.0:

| How the script was run | Time |
|---|---|
| plain `java` | 151 ms |
| jbx | 258 ms |
| `jbang.cmd` with the native binary | 429 ms |
| `jbang.cmd` with the jar | 1241 ms |

## Limits

- The native library is Windows x64 only. Windows on ARM, macOS and Linux use the jar.
- JBang integrations that need a JVM (Quarkus, JReleaser and others) do not work in the native build. `jbx.exe -Xjr:runtime=jvm` runs the jar instead.
- `jbx app install` writes shortcuts that call `jbang`, so they need JBang on the PATH as well.
- Arguments outside the system code page (for example Greek or Japanese on a Western system) reach the script as `?`, as with `jbang.cmd` and plain `java`.
- `install`, `uninstall` and `update` are jbx's own commands. To run a script or alias with one of those names, use `jbx run <name>`.
- Little tried so far: Ctrl+C, interactive use (jshell, trust prompts), a machine with no JDK.

## What differs from JBang

- `src/main/java/dev/jbang/JbxCall.java` is JBang's `Main.main` returning the exit code instead of exiting.
- `tools/PatchRun.java` changes one thing in JBang's `Run` class at build time, so that the command it prints can be collected in the same process.
- `src/main/java/jbx/CmdLine.java` removes the `cmd` escaping from that command, and doubles backslashes in front of quotes so an argument such as `a b\` arrives intact.
- The native image is built without `--exact-reachability-metadata`.

## Build

    .\fetch-jbang.ps1
    mvn -Pnative package            # target\jbx.dll (GraalVM 25 and the MSVC build tools)

A `v*` tag builds, tests and releases on GitHub Actions.

## License

MIT. JBang is MIT, copyright Max Rydahl Andersen: see [NOTICE](NOTICE). The native library is built with Oracle GraalVM, under the GraalVM Free Terms and Conditions.
