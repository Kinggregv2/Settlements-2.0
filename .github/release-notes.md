First Fabric release for Minecraft 26.3. Early alpha: expect bugs. New worlds only.

## Which download

**Client / singleplayer: `Settlements2-client-mc26.3.zip`**
Settlements 2.0 and Settlements 2.0: Roads. Put both jars in your `mods` folder along with
[Fabric API](https://modrinth.com/mod/fabric-api).

**Server: `Settlements2-server-mc26.3.zip`**
Settlements 2.0, Roads and **Guards**. Put all three jars in the server's `mods` folder along with
[Fabric API](https://modrinth.com/mod/fabric-api) and [Carpet](https://modrinth.com/mod/carpet) (Carpet is only needed
for Guards). **Players joining the server need nothing installed.**

The single jars are attached too.

## What's in it

- **Settlements 2.0**: hamlets, villages, towns, market towns, cities and capitals with walls, castles, districts and
  fields, generated with the world, of vanilla blocks only.
- **Settlements 2.0: Roads**: roads between the settlements, with bridges, lamps, signposts, inns and camps.
- **Settlements 2.0: Guards** (new, server side): each settlement's guards are Carpet fake players, so they look like
  real players in armour. They stand at the gates, patrol the streets and walls, fight hostile mobs, and turn on players
  who hurt a guard, a villager or an iron golem. They only come out while a real player is near (`maxGuards` caps them),
  drop nothing, take no player slot, don't block sleeping, and their join/leave/death messages are hidden.
  `/s2 guards` lists them; settings are in `config/settlements2_guards-common.toml`.

## Needs

Minecraft 26.3, Fabric Loader 0.20.1+, Fabric API, Java 25. Guards also needs Carpet 26.3.
