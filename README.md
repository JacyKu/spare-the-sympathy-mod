# Spare the Sympathy

A client-side Fabric mod for Minecraft 1.20.4 that integrates Monumenta with [sts.deepa.cat](https://sts.deepa.cat): save, share and export builds from the Mechanical Armory, cache other players' builds with `/ps`, `/pa` and `/vc`, upload Runestone Codex decks and card collections, highlight build skill picks on the Class Selection GUI, upload in-game items as custom items, and dump resource pack textures into STS spritesheets.

## Commands

- `/sts` or `/sts help` - Show the command list in chat.
- `/sts link` - Link your Minecraft profile to your STS Discord account.
- `/sts upload_item` - Upload the held item as a custom item on your linked account; duplicates are skipped.
- `/sts dump [dir]` - Dump Monumenta item textures and metadata into a local folder (default folder if omitted).
- `/sts upload_textures [dir]` - Upload an existing texture dump to STS (moderator only).
- `/sts export_build <player> <build name>` - Generate a shareable builder link for a viewed player's cached build.
- `/sts upload_build <player> <build name>` - Upload a viewed player's cached build to your linked account.
- `/sts config` - Open the mod configuration screen.
- `/buildstealer2000 <player>` - Alias for `/ps <player>`; opens their stats GUI and caches their build.

`<build name>` accepts spaces.

## Buttons

- **Mechanical Armory** - `Export Link`, `Save to Profile` and `Link Account` appear as draggable on-screen buttons (positions configurable in Mod Menu). Shift-click `Export Link` or `Save to Profile` to skip the name prompt. `Export Link` creates a shareable build link, while `Save to Profile` stores the build on your linked account.
- **Viewed-player GUIs** - while browsing another player with `/ps`, `/pa` or `/vc`, the PS/PA/VC buttons show whether each part of their build is cached and open that view, `Next` opens the next view for the same player, and `Upload` / `Export` save the cached build to your account or create a shareable link. Shift-click Upload/Export to skip the name prompt.
- **Runestone Codex** - click `Upload Deck to My Decks` on the Deck Overview to save the open deck to your linked account, or `Update Owned Cards on STS` on Card Storage to update your owned card collection.
- **Class Selection** - the skill picker overlay lets you load a build ID or STS build link to highlight its skill, spec and enhancement slots and compare them with your current character. Visibility, highlight colors, border-only mode and positions are configurable in Mod Menu.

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
