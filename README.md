# Settlements 2.0 and Settlements 2.0: Roads

Fabric mods for Minecraft 26.3 that fill a new world with medieval realms as it generates: capitals, cities,
towns, villages and hamlets, the lands of pillagers between them, and roads joining them all. Everything is planned
with the world and built as its chunks generate, on the land as it is.

## Read this first

- **Not in a playable state yet.** This is an early alpha.
- **Made with three AIs** (Claude, ChatGPT and Gemini), so expect a lot of bugs and issues.
- **New worlds only.** Do not use it on an existing world.
- **Vanilla blocks only.** Nothing from other mods is ever placed (no modded woods, trees or signs).
- **Fabric 26.3** (Fabric API needed). Ported from the NeoForge 1.21.1 version: FreeTerraForged and Worldgen
  Accelerator are not on 26.3, so it runs on vanilla terrain.
- **Slow:** a new world takes a long time to load and to generate. [Worldgen Accelerator](https://github.com/agneht26-dotcom/wgaccel)
  speeds it up a bit.
- **The first roads take longer to generate** than the ones after them.

## Screenshots

<img src="screenshots/01-walled-town-and-fields.webp" alt="A walled town with a moat, ringed by fields and forest" width="100%">

<img src="screenshots/02-town-and-distant-city.webp" alt="A walled town among fields, a city in the distance" width="49%"> <img src="screenshots/03-city-walls-over-river.webp" alt="A city's walls and gate towers bridging a river" width="49%">
<img src="screenshots/04-river-town-and-bridge.webp" alt="A town by a river with a stone bridge" width="49%"> <img src="screenshots/05-village-on-river-bend.webp" alt="A village on a river bend with its fields" width="49%">
<img src="screenshots/06-forest-village-and-windmill.webp" alt="A village and windmill in a forest clearing" width="49%"> <img src="screenshots/07-village-fields-in-forest.webp" alt="A village's fields cut out of the forest" width="49%">
<img src="screenshots/08-walled-town-in-forest.webp" alt="A small walled town in a forest" width="49%"> <img src="screenshots/09-towns-in-a-valley.webp" alt="A town and a city in a wide valley" width="49%">

*These are cherry-picked results: there are a lot of issues in the mod at the moment.*

## Settlements 2.0 (`settlements2`)

- **Settlements of every size:** capitals and cities walled several times over with their suburbs and fields, market
  towns, towns, villages and hamlets, grouped into kingdoms.
- **Walls and castles:** stone walls with towers, gatehouses, posterns and moats, and a castle in the larger towns.
- **Towns that fit the land:** streets, squares and districts laid out by a city planner, terraces and ramps on
  slopes, bridges over rivers, docks and harbours on the water.
- **Buildings:** landmarks, houses, shops and workshops with furnished interiors, built to each climate's materials.
- **The countryside:** fields, windmills, pastures and farmsteads.
- **Pillagers:** camps, outposts, fortresses and pirates' coves in the land between the realms.
- **Commands** (operators): `/s2 here`, `/s2 nearby`, `/s2 find`, `/s2 list`, `/s2 biggest`, `/s2 status`.
- **Config:** `config/settlements2-common.toml`; `radius` sets how far from the world's centre settlements are planned.

## Settlements 2.0: Roads (`settlements2_roads`)

Needs Settlements 2.0. Roads between the settlements, planned over the same area: royal roads between the great towns,
trade roads, lanes and tracks that follow the land, with bridges, lamp posts, sign posts, milestones, travellers' camps
and inns along them.

## Settlements 2.0: Guards (`settlements2_guards`)

Server side only: players joining the server need nothing installed. Needs Settlements 2.0, Fabric API and
[Carpet](https://modrinth.com/mod/carpet) on the server. Each settlement's guards are Carpet fake players, so they look
like real players (default skins, in armour with a sword and shield) and show in the tab list.

- **Posts:** two at each town gate, patrols round the streets (lamp to lamp) and along the town walls.
- **Fighting:** they attack hostile mobs near them, and turn on a player who hurts a guard, a villager or an iron golem
  (for `grudgeSeconds`, that settlement's guards only).
- **Cost:** guards only come out while a real player is near a settlement (`wakeDistance`) and leave when none has been
  for 30 seconds; `maxGuards` caps them across the world (each is about as costly as a real player).
- **Fair play:** a guard's death drops nothing; guards pick nothing up, take no player slot (a full server is full of
  real players), don't count for sleeping through the night, and their join, leave and death lines are hidden.
- **Paths:** guards find their way round houses and walls (an A* search over the blocks).
- **Command:** `/s2 guards` (operators) lists the guards out; `/s2 guards selftest` checks the path search and its
  checker. Config: `config/settlements2_guards-common.toml`.

## Settlements 2.0: Guard Helper (`settlements2_guard_helper`)

Optional, client side. On a server running Guards, a player's game finds the walking paths for the guards near them,
taking that work off the server. It cannot control the guards:

- It only ever sends back a list of places. The server checks every path in full against its own world (each step a
  guard can really take, from where the guard stands to where it is going, not too long) before a guard walks it.
- Each path is asked of two helpers. If they disagree (one finds a path, the other says there is none) or neither
  answers with a path that holds, the server finds the path itself.
- A helper shown wrong three times within ten minutes is blacklisted (`config/settlements2_guards-blacklist.txt`) and
  asked nothing more. Three strikes rather than one, because an honest helper's blocks can lag a moment behind the
  server's.
- The code is all open (GPL-3.0). No mod can prove to a server which code it is running, open or closed, so nothing is
  trusted on a helper's word: every answer is checked.


## Needs

- Fabric API (required).

## Building

Java 25 (the planner core alone builds on Java 21).

```
./gradlew build                                   # both mods with all tests; jars in fabric/build/libs and roads/build/libs
./gradlew -Ps2.coreOnly=true :core:test           # the planner's tests only
./gradlew -Ps2.coreOnly=true :preview:run --args="--atlas --out out/atlas.png"   # city maps without the game
```

| Path | What it is |
|---|---|
| `core/` | the planner: pure Java with no Minecraft code (a test enforces it) |
| `fabric/` | Settlements 2.0, the mod; it compiles `core` into its jar |
| `roads/` | Settlements 2.0: Roads |
| `guards/` | Settlements 2.0: Guards (server side, needs Carpet); `guards/src/common` is the path code shared with the helper |
| `guards-helper/` | Settlements 2.0: Guard Helper (client side, optional) |
| `preview/` | renders plans to PNG maps without the game |

## Licence and credits

GNU General Public License v3.0 (GPL-3.0); see `LICENSE`. The mods build on:

- watabou's [Medieval Fantasy City Generator (TownGeneratorOS)](https://github.com/watabou/TownGeneratorOS), GPL-3.0:
  the city planner is a Java port of it;
- [TongDaWay](https://github.com/Hello-LuckyHuang/TongDaWayMod) by hello_luckyhuang, GPL-3.0: road planning code and
  roadside templates;
- [RoadWeaver](https://github.com/shiroha-233/RoadWeaver) by shiroha-233, MIT: roadside templates;
- [JTS Topology Suite](https://github.com/locationtech/jts), Eclipse Distribution License 1.0.

The details, and the projects whose ideas were used without their code, are in `THIRD_PARTY_NOTICES.txt`; the licence
texts in `LICENSES/`.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
