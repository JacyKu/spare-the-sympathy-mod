# Spare the Sympathy

A client-side Fabric mod for Minecraft 1.20.4 that integrates Monumenta with [sts.deepa.cat](https://sts.deepa.cat): save, share and export builds from the Mechanical Armory, cache other players' builds with `/ps`, `/pa` and `/vc`, upload Runestone Codex decks and card collections, highlight build skill picks on the Class Selection GUI, upload in-game items as custom items, and dump resource pack textures into STS spritesheets.

## Features

- **Account linking** - `/sts link` (or the Armoury's `Link Account` button) connects your Minecraft profile to your STS Discord account so builds, decks and items can be saved to it.
- **Mechanical Armory integration** - adds `Export Link`, `Save to Profile` and `Link Account` buttons to the Mechanical Armory as draggable on-screen buttons; positions are configurable in Mod Menu. Shift-click `Export Link` or `Save to Profile` to skip the name prompt.
- **Build sharing and saving** - `Export Link` creates a shareable STS build link, while `Save to Profile` stores the build on your linked account. Unknown equipment is created automatically as a custom item when you save a build.
- **Viewed-player builds** - browse another player with `/ps`, `/pa` and `/vc` (or `/buildstealer2000 <player>`); the mod caches their equipment, abilities and charms, with PS/PA/VC, `Next`, `Upload` and `Export` buttons in those GUIs.
- **Runestone Codex uploads** - on the Runestone Codex screen, click `Upload Deck to My Decks` on the Deck Overview to save the open deck to your linked account's My Decks, or `Update Owned Cards on STS` on Card Storage to update your owned card collection.
- **Skill picker overlay** - on the Class Selection GUI, load a build ID or STS build link to highlight the skill, spec and enhancement slots for that build and compare them with your current character. Visibility, highlight colors, border-only mode and positions are configurable in Mod Menu.
- **Build signs** - right-click a sign containing `[STS]` and a build ID (on separate lines or the same line) to post the build's clickable link in chat.
- **Commands** - `/sts help`, `/sts link`, `/sts upload_item`, `/sts dump [dir]`, `/sts dump upload [dir]`, `/sts upload_textures [dir]`, `/sts export_build <player> <build name>`, `/sts upload_build <player> <build name>`, `/sts config`, and `/buildstealer2000 <player>`. `<build name>` accepts spaces.
- **Item uploads** - `/sts upload_item` uploads the item in your main hand to your custom items; duplicates are skipped.
- **Texture dump and upload** - `/sts dump [dir]` renders the Monumenta items API through the in-game CIT/ETF/EMF pipeline into STS spritesheets. Moderators can upload a dump with `/sts dump upload [dir]` or upload an existing dump with `/sts upload_textures [dir]`.

## Requirements

- Minecraft 1.20.4
- Fabric Loader 0.18.6+
- Java 17+
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Cloth Config](https://modrinth.com/mod/cloth-config)
- [CIT Resewn](https://modrinth.com/mod/cit-resewn) 1.1.4-1.1.5
- [Entity Texture Features](https://modrinth.com/mod/entitytexturefeatures) 7.0.8
- [Entity Model Features](https://modrinth.com/mod/entity-model-features) 3.0.10
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional)

## Building

```bash
./gradlew build
```

The built jar is at `build/libs/spare-the-sympathy-1.0.0.jar`.

## Running

```bash
./gradlew runClient
```

## Dumping items

In-game, run:

```
/sts dump
```

The command fetches all items from the Monumenta API, renders each with its in-game textures, and writes a spritesheet and its metadata JSON. The output paths are printed in chat when the dump finishes.

Moderators can upload a dump directly to STS:

```
/sts dump upload
```

This dumps the textures and uploads them when the dump finishes. To upload an existing dump instead, run `/sts upload_textures [dir]`. Both accept an optional directory argument. The site verifies that your linked account is a moderator and checks this install's device token before processing the sheets.

## Animated and oversized items

The dump captures every frame of animated item textures into horizontal strips on a dedicated spritesheet (`sts-itemsheet-anim.png`, separate from the static sheet). The manifest records the per-frame dwell times (in ticks, 50 ms each), a per-entry `sheet` field, and frame 0 is also used as the static icon. Items whose icon extends beyond the 16-unit icon box (e.g. oversized models such as the Plate of Nessi) are re-captured at a wide projection and cropped to their content bounds, with the resulting cell size recorded in the manifest (`w`/`h`).

## Source

The source for the mod lives at [JacyKu/spare-the-sympathy-mod](https://github.com/JacyKu/spare-the-sympathy-mod).
