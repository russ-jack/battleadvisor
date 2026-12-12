---
permalink: jakyri/battleadvisor/notice
title: NOTICE
type: note
---

# Battle Advisor — Data and asset notices

## Competitive sets

The bundled `competitive_sets.json` identifies every imported set with `source`, `format` and `setName`.

- **Smogon dex** sets come from the public `dex` section of the `@smogon/sets` package at `https://play.pokemonshowdown.com/data/sets/`. These sets are copyrighted by Smogon.com and its contributors. They are included after the project user/maintainer reported receiving permission to use them. This notice does not claim that the data is public domain or MIT-licensed.
- **Showdown stats** sets come from the `stats` section of the same package. The package states that stats-derived data is distributed under the MIT License: `https://github.com/smogon/pokemon-showdown/blob/master/LICENSE`.

Short Spanish strategy cards in this project are original summaries, not verbatim copies of Smogon analyses. Smogon and Pokémon Showdown are references, not endorsements of this unofficial mod.

Dataset documentation and loading notices:

- `https://play.pokemonshowdown.com/data/sets/README.md`
- `https://play.pokemonshowdown.com/data/sets/LICENSE`
- `https://www.smogon.com/dex/`
- `https://github.com/pkmn/smogon`

## Sprites

Raid and party portraits may be downloaded once from the PokeAPI sprites repository and cached locally:

`https://github.com/PokeAPI/sprites`

Pokémon, Pokémon names, sprites and related game data belong to their respective owners. Battle Advisor is unofficial and is not affiliated with Nintendo, Game Freak, The Pokémon Company, Smogon, Pokémon Showdown, Cobblemon or DiosesMon.

## Local learning

`learning.json` is created only after the user enables local learning. It contains aggregate species/move/switch counts observed by the client, not chat logs or personal identifiers. It is never uploaded by this mod.
