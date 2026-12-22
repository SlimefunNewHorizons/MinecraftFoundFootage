<!-- credits:start -->
> **Credits & license.** Port and maintenance by [JackStar6677-1](https://github.com/JackStar6677-1) and [DrakesCraft Labs](https://github.com/SlimefunNewHorizons). Original authors: [SpacePotatoee](https://github.com/SpacePotatoee) (upstream [SpacePotatoee/MinecraftFoundFootage](https://github.com/SpacePotatoee/MinecraftFoundFootage)), [SpacePotatoee](https://github.com/SpacePotatoee), [HerrChaos](https://github.com/HerrChaos), [Chagui68](https://github.com/Chagui68), [mporter012](https://github.com/mporter012), [ilgax](https://github.com/ilgax), [BillyHilde](https://github.com/BillyHilde), [ElFo2K](https://github.com/ElFo2K), [RayTheMaymay](https://github.com/RayTheMaymay), [HadwinOFE](https://github.com/HadwinOFE), [ItzSkyeYT](https://github.com/ItzSkyeYT), [N4TH4NOT](https://github.com/N4TH4NOT). Upstream license: **GNU General Public License v3.0** (see [LICENSE](LICENSE)). Details: [docs/UPSTREAM_ATTRIBUTION.md](docs/UPSTREAM_ATTRIBUTION.md) · Policy: [Rights & Attribution](https://github.com/SlimefunNewHorizons/.github/blob/main/RIGHTS_AND_ATTRIBUTION.md). Independent community project, not affiliated with or endorsed by the original authors or the official Slimefun team.
>
> **Créditos y licencia.** Port y mantenimiento por [JackStar6677-1](https://github.com/JackStar6677-1) y [DrakesCraft Labs](https://github.com/SlimefunNewHorizons). Autores originales: [SpacePotatoee](https://github.com/SpacePotatoee) (upstream [SpacePotatoee/MinecraftFoundFootage](https://github.com/SpacePotatoee/MinecraftFoundFootage)), [SpacePotatoee](https://github.com/SpacePotatoee), [HerrChaos](https://github.com/HerrChaos), [Chagui68](https://github.com/Chagui68), [mporter012](https://github.com/mporter012), [ilgax](https://github.com/ilgax), [BillyHilde](https://github.com/BillyHilde), [ElFo2K](https://github.com/ElFo2K), [RayTheMaymay](https://github.com/RayTheMaymay), [HadwinOFE](https://github.com/HadwinOFE), [ItzSkyeYT](https://github.com/ItzSkyeYT), [N4TH4NOT](https://github.com/N4TH4NOT). Licencia original: **GNU General Public License v3.0**. Detalle en [docs/UPSTREAM_ATTRIBUTION.md](docs/UPSTREAM_ATTRIBUTION.md).
<!-- credits:end -->

# Minecraft Found Footage

![Minecraft Found Footage](MinecraftFoundFootage.png)

A found-footage **Backrooms horror mod** for Minecraft (Fabric 1.20.1). It is a fork of
[SPBackrooms-Revamped](https://github.com/SpacePotatoee/SPBackrooms-Revamped) by SpacePotato. It adds a route through
the levels, a camcorder, walkie-talkies, and a **Skin Walker with AI** that learns from players, copies their voice
and hunts them.

---

## Getting in

1. In the overworld, get stuck inside a wall (suffocate). The screen glitches and you fall into **Level 0**.
2. The first time, a terms screen explains every download (voice and speech models) and how voices are used. You
   must accept it before you can enter.
3. Your overworld inventory is stored. You start with only a **Camcorder** and a **Walkie-Talkie**.
4. Get to the exit of each level to reach the next one. The exits of the last level lead back home.
5. Back in the overworld you get your inventory back. **The Camcorder and the Walkie-Talkie stay with you.** If you
   already carry them when you fall in again, you keep the same ones (never two of each).

---

## Levels

The route changes per world. **Level 0 is always first.** The world seed shuffles the other levels, and no level
repeats. **The route is shared:** the first player to leave a level decides where its exits lead, and everyone who
leaves that level later goes to the same place. Level FUN sends the group to a random level still to come, and that
choice is kept for everyone after them.

When a level change leaves you lying on the floor (Level 0, Level 1, Level 2, Poolrooms, Infinite Field, Level 324),
you **get up** with a short animation.

| Level | What it is |
|-------|------------|
| **Level 0** | The yellow rooms. Humming lights, intercom announcements and flickers. Always the first level. |
| **Level 1** | Concrete warehouse with fog and crates. Blackouts bring out the **Smiler**. |
| **Level 2** | Narrow pipe corridors. Ambience and sudden warps. |
| **Poolrooms** | Tiled pools with water reflections and a slow sunset. |
| **Infinite Field** | Endless grass field under the sky, with a lonely music loop. |
| **Level 324** | Puddles that depend on the world seed, and a screech in the distance. |
| **Level 94** | A cartoon town split into zones. The **Neighbor** and the **Paper Police** live here. Its music breaks apart zone by zone. Its layout and exits depend on the world seed. |
| **Level FUN** | A party that is not fun. A lobby, three slides and a maze of doors with the **Partygoers**. See below. |

### Level FUN

1. **The lobby.** A party room with tables, cakes, confetti and balloons. The Partygoers follow you around, but never
   come closer than 3 blocks. Here you are safe.
2. **The slides.** Three closed slides: red, blue and yellow. While you slide down, the windows show the levels still
   to come, with their exits. Nothing tells you which one is the way out. Every slide drops you somewhere random in
   the maze.
3. **The maze.** Corridors and doors. Doors only lead to safe rooms with cupcakes: eating one gives Speed II for 8
   seconds. Close the doors behind you to stay safe.
4. **The music.** While the happy music plays, the Partygoers are frozen. When it cuts out with a record scratch, the
   chase music starts and they run at you. They only go through open doors, crouching. If you lock yourself in, they
   open a door.
5. **The coins.** Collect **5 coins per player** together. The counter is on the left of the screen. With all of them
   the whole group leaves to the next level.
6. **Caught.** A catch animation plays, different from the front, from behind, from the sides or while crouching.
   Then you watch the rest of the round from inside a teammate. You can not leave their body, talk or write in the
   chat. If everybody is caught, the maze is built again from scratch and you start over from the lobby.

The round is for the players in Level FUN when the first one goes down a slide: they set the maze size and the coin
goal. Anyone arriving later waits in the lobby for the next round.

---

## Entities

| Entity | Where | Behavior |
|--------|-------|----------|
| **Skin Walker** | Any level | Captures the quietest player when nobody looks, takes their skin and voice, and talks to the others. In its true form it is invulnerable. |
| **Smiler** | Level 1 | Appears in the dark during blackouts. |
| **Neighbor** | Level 94 | Watches from afar, then follows you and talks from where you are not looking. If he reaches you, you go back to the start of the zone. |
| **Paper Police** | Level 94 | A Level 94 event. |
| **Partygoer** | Level FUN | Yellow, smiling, holding a balloon. Frozen while the happy music plays, chases you when it stops. |
| **Walker** | `/preview` | Creature with procedural (IK) legs, still in development. |

---

## Items

| Item | How it works |
|------|--------------|
| **Camcorder** | Right click: turn on or off (VHS view). `J`: take a photo. `K`: start or stop recording a video. Photos and videos are saved on your computer. |
| **Walkie-Talkie** | Hold it in your hand and talk: everyone in the same level who carries one hears you. |
| **Backshroom** | Food. |
| **Canned Food** | Food. It could be rotten. |

`R` toggles the flashlight.

### Walkie-Talkie

- **Talk:** hold the walkie-talkie in your main hand or off hand and talk with Simple Voice Chat.
- **Listen:** you hear the radio if the walkie-talkie is anywhere in your inventory.
- **Range:** 512 blocks, only inside the same level. Players already in proximity range hear you directly, not twice.
- **Sound:** radio voices go through a small-speaker filter with static.
- **Skin Walker:** sometimes the Skin Walker also talks through the radio, with the voice of the friend it took.
  Do not trust every voice you hear on the radio.

---

## The Skin Walker AI

### 1. Capture
The Skin Walker picks the player who talks the least in voice chat. It takes them when no one is watching. Talking
too loud makes you visible to it.

### 2. Learning
Before the capture it already studies its victim. It learns:

| Metric | Description |
|--------|-------------|
| `aggression` | Aggression level |
| `caution` | Tendency to be cautious |
| `predictability` | How predictable the movement is |
| `sprint_tendency` | Sprint frequency |
| `sneak_tendency` | Sneak frequency |
| `jump_frequency` | Jump frequency |
| `avg_speed` | Average speed |
| `movement_variance` | Movement variability |

### 3. Mimicry
It moves like the victim and answers what players say or write nearby. Its voice follows the entity. It picks a voice
in this order:

1. **Real phrases** recorded from the victim, when one fits the answer.
2. **Cloned voice**: a new sentence in the victim's voice (OmniVoice, through the native runtime in `natives/omnivoice`).
3. **Robotic voice**: formant synthesis.

What players say in voice chat is turned into text (**speech-to-text** with Vosk), so it can answer it.

### 4. Hunt
In its true form it uses what it learned to predict where you go and ambush you.

### Voice Modulator
Every player's voice goes through the same robotic filter, so nobody can tell who is who.

---

## Languages

- **Entities fully speak English and Spanish.** On the first join the mod picks your game language (English if it is
  not one of them) and tells you how to change it.
- **`/skinwalkerlang <en|es|auto>`** changes the Skin Walker's language for you. `auto` answers in the language you
  speak. Language detection knows Spanish, English, German, French, Italian and Portuguese.
- **The Neighbor's lines follow the server owner.** When the owner (the host in singleplayer or LAN, or an operator
  with permission level 4) runs `/skinwalkerlang`, the Neighbor talks to everyone in that language. With `auto`, or
  before the owner picks one, each player reads him in their own game language.
- **Interface translations:** English, Spanish (Spain and Mexico), German, French, Portuguese (Brazil), Russian,
  Turkish, Chinese (Simplified and Traditional) and Valencian.

---

## Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/skinwalkerlang <lang>` | Sets your Skin Walker language (`en`, `es`, `auto`). From the owner, it also sets the Neighbor's language. | Everyone |
| `/skinwalker <player>` | Makes the Skin Walker capture a player. | OP |
| `/release <player>` | Releases a captured player. | OP |
| `/skinwalkertest say <message>` | Shows what the Skin Walker would answer to a message: language, matched keyword, delay and answer. It also speaks the answer next to you with the robotic voice. | OP |
| `/skinwalkertest listen` | Turns test mode on or off. While on, what you write in chat or say in voice chat is answered by a test Skin Walker. | OP |
| `/level <level>` | Sends you to a level (or back to the overworld). | OP |
| `/casttothebackrooms <players>` | Sends players into the backrooms. | OP |
| `/backroomsevent <event>` | Starts an event: `flicker`, `blackout`, `intercom`, `music`, `ambience`, `warp`, `sunset`. | OP |
| `/gimmmiemyinventoryback` | Gives you back your stored overworld inventory. | OP |
| `/preview <entity>` | Spawns a frozen entity (no AI) to look at its model. | OP |
| `/voicetest` | Checks that Simple Voice Chat is loaded and plays a test sound. | Everyone |
| `/integritytest` | Checks levels, entities, components and voice chat. | Everyone |

---

## Configuration

Open the settings with **Mod Menu**.

- **Video:** real camera, camera roll and smoothing, VHS effect and aspect ratio, hands, motion blur.
- **Shaders:** shadows, volumetric light, puddles, Level 1 fog, reflections, light render distance, grass and bird
  quality.
- **Server:** exit spawn radius, speech-to-text (on/off and model), voice cloning (on/off).

---

## Requirements

- Minecraft 1.20.1
- Fabric Loader 0.16.5+
- Java 17+
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) 1.20.1-2.4.32+ (**required**)
- [GeckoLib](https://modrinth.com/mod/geckolib) 4.4.9+ (**required**)
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional, for the settings)

Veil, Cardinal Components, MidnightLib, Vosk and the AI libraries come inside the mod JAR.

---

## Installation

1. Download the JAR from [Releases](https://github.com/SlimefunNewHorizons/MinecraftFoundFootage/releases).
2. Put it in the `mods/` folder with the required mods.
3. Start the game. Accept the terms screen the first time you fall into the backrooms.

## Building

```bash
./gradlew build
```

```bash
./gradlew test
```

`test` runs the mod's own test runner (`ModTestRunner`): route, seeds, layouts, voices, music, translations and
resources.

---

## Tips

- Turn on the camcorder in dark places. The VHS view is part of the experience.
- Keep your walkie-talkie. It is the only way to talk to friends in another part of the level.
- Talk quietly. Loud players get noticed.
- If a friend sounds strange on the radio, ask them something only they would know.

---

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).

---

## Credits

- **Original mod (SPBackrooms-Revamped)** - [SpacePotatoee](https://github.com/SpacePotatoee), Herr Chaos
- **Russian translation** - MetaOne
- **AI update, levels and integration** - [Chagui68](https://github.com/Chagui68)
- **Contributors** - [Squidkiller](https://github.com/mporter012), [Billy_Hilde](https://github.com/BillyHilde), ElFo2K, Ilgaz, JackStar, [Ray](https://github.com/RayTheMaymay), Hadwin, Mel B, [N4TH4NOT](https://github.com/N4TH4NOT)
- **AI libraries** - JavaAI, JavaChatAI
- **Voice** - Simple Voice Chat API, OmniVoice, Vosk
- **Animations** - GeckoLib
- **Components** - Cardinal Components API
- **Rendering** - Veil

---

> *"You're not alone in the Backrooms... something is watching you."*
