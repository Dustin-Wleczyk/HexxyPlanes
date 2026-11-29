# HexxyPlanes for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/Real-Septicake/HexxyPlanes) · [Pinned source and original notices](https://github.com/Real-Septicake/HexxyPlanes/tree/3ab84a9f6435e98640e28abf5799ae935fdd4c5e)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: Real-Septicake (2025)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the Gradle wrapper in `port/`. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](port/dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. The historical HexPort-produced artifacts are currently available through the local build-input kit. A fresh checkout needs access to those exact files before it can build.

```sh
cd port
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `cd port` followed by `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `port/build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`

### Optional runtime integrations

Oneironaut `[0,)`, Hexical `[2.0.0+26.3.1]`

### Pinned local build and verification inputs

- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r34.e4eb6b46ee9b` (pinned-base)
- `maven.modrinth:geckolib:5.5.7` (hexxyplanes-runtime)
- `org.hexcasting.addons.fixture:hexal:0.3.1+26.3.1.r34.568681200796` (hexxyplanes-runtime)
- `org.hexcasting.addons.fixture:moreiotas:0.1.2+26.3.1.r34.b22010d34be5` (hexxyplanes-runtime)
- `org.hexcasting.addons.fixture:oneironaut:0.5.0+26.3.1.r34.039b42cef855` (hexxyplanes-runtime)

## Notices

The original notice and upstream authoring files are retained at their original paths. The port build also carries the applicable project notice. The pinned upstream source remains at the repository root. The NeoForge 26.3 implementation, build, and guide inputs live in `port/`. [Port provenance](port/PORT-SOURCE.json)


## Original upstream documentation

# Hexxyplanes

[![powered by hexdoc](https://img.shields.io/endpoint?url=https://hexxy.media/api/v0/badge/hexdoc?label=1)](https://github.com/hexdoc-dev/hexdoc)

A small personal dimension, perfect for all your secret keeping needs

## A Note on Oneironaut interop:
In order to use Oneironaut with this mod you must use the most recent version present in the [Hexxy4 modpack repo](https://github.com/ChloeTax/hexxy4/blob/main/mods/oneironaut-fabric-1.20.1-0.5.0.jar), or the version present on this [repo](https://github.com/Real-Septicake/HexxyPlanes/blob/main/libs/oneironaut-fabric-1.20.1-0.5.0-ad811dc.jar) (direct links to Oneironaut JAR files). The file downloaded by the current version of the PackWiz file as of 12/22/2025 _will not work_.

### Issues pertaining to a `NoClassDefFoundError` will not be handled unless you show that you have gotten the most recent version from either of the linked locations.

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/port/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
