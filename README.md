# EasyMine — one-click Fabric mod

Minecraft 1.21.11 · Fabric · Java 21

## How to use

1. Install Fabric API.
2. Install EasyMine in `.minecraft/mods`.
3. For singleplayer, this is sufficient: the integrated server loads the mod too.
4. For multiplayer, the server administrator must install this same mod on the server. The server remains authoritative over block breaking.

When enabled, left-click a block once. The selected mode determines what the server breaks.

## Modes

- **Single block** — only the block you clicked.
- **Area** — a horizontal rectangle. Width and height can each be 1–5.
- **Connected same blocks** — nearby touching blocks of the same block type, such as a connected ore vein.
- **Axe-only tree harvesting** — automatically activates when an axe is held and the clicked block is a log; it does not appear in the mode cycle or Mod Menu settings.
- **Automatic tree harvesting** — this is not a selectable mode. When you hold an axe and click a log, connected logs and nearby leaves are included automatically. With any other tool, the selected mode is used. Leaf drops use vanilla loot tables and are not guaranteed; vanilla drop chances and tool rules remain in effect.

The server processes the request using vanilla server-side block breaking, so block-break events, tool durability and loot handling are applied. If the tool breaks during a batch, the batch stops.

## Controls

- `V` — enable / disable EasyMine.
- `B` — cycle mode.
- Left mouse button — mine the selected block or group in one click.

Both keys can be rebound in **Options → Controls → Key Binds**.

## Mod Menu

With Mod Menu installed, open EasyMine settings to change:
- Enabled state
- Mining mode
- Area width (1–5)
- Area height (1–5)

Settings are saved to `config/easymine.properties`.

## Build through GitHub Actions

1. Create an empty GitHub repository.
2. Extract this ZIP.
3. Upload the contents of the extracted folder to the repository root (including the hidden `.github` folder).
4. Commit the files.
5. Open Actions and run `Build EasyMine`.
6. Download the `EasyMine-JAR` artifact.

Only the regular mod JAR is built; the sources JAR is not generated.

## Dependencies

- Minecraft 1.21.11
- Fabric Loader 0.18.1
- Fabric API 0.141.7+1.21.11
- Fabric Loom 1.14.1
- Gradle 9.2.1
- Java 21
- Mod Menu 17.0.1 (optional)

## Build verification

The project is authored for the versions above but has not been compiled in this environment. The first GitHub Actions run is the compilation check. If it fails, share the complete error log so the source can be corrected against the exact compiler output.


## Fix in this revision
- Uses `World.isClient()` instead of direct access to the private `World.isClient` field.
- Uses `ServerPlayerEntity.getEntityWorld()` to retrieve the server world.
