# Create: Cobble Egg Filter

A new **Create** filter type for **Cobbreeding** Pokémon eggs. Put the **Pokémon Egg Filter** anywhere Create accepts
a filter (funnels, belts, mechanical arms, smart observers, Stock Keeper categories...) and sort eggs by what will
hatch from them.

## Criteria

| Criterion | Options |
|---|---|
| Nature | any of the 25 natures |
| Shiny | Any / Yes / No |
| Hidden ability | Any / Yes / No |
| 31 IV in | pick which stats must be 31: HP, Atk, Def, SpA, SpD, Spe |
| Egg moves | Any / Yes (at least one inherited move) / No |

Three modes, with the same icons as Create's Attribute Filter:

- **Allow (all criteria)**: eggs pass only if they match every criterion you set (default).
- **Allow (any criterion)**: eggs pass if they match at least one.
- **Deny**: eggs that match any criterion are blocked; everything else passes.

With no criteria set, the filter accepts any Pokémon egg.

## How to get it

Crafting: **brass nugget + egg + brass nugget**, in a row. Like Create's own filters, a fresh filter has no settings
until you right-click it to open its screen. Crafting the filter alone clears it, and a configured filter plus a clean
one copies the settings.

## Egg encryption

Cobbreeding can encrypt egg data (`eggEncryptionEnabled` in `config/cobbreeding/main.json`).

- **Encryption off:** everything works on both server and client.
- **Encryption on:** egg data can only be read on the server, where the key lives. Funnels, belts and arms sort
  normally. Screens that test filters on the client cannot see the data.

If the server's encryption key changes, eggs encrypted with the old key are treated as unreadable and match no
criterion. They are never misread as "not shiny".

## Requirements

- Minecraft 1.21.1, NeoForge 21.1+
- Create 6.0.10+
- Cobblemon 1.8.4+
- Cobbreeding 2.4.1+
- JEI (optional): adds an info page for the filter

Install on both the server and the client.

## Notes

The filter icon and screen use Create's and Cobbreeding's own textures, loaded at runtime from those mods; no assets
from them are bundled. Source code under the MIT license:
[github.com/Hallimasa/CobbleEggFilter](https://github.com/Hallimasa/CobbleEggFilter).
