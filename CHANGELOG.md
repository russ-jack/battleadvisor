---
permalink: jakyri/battleadvisor/changelog
title: CHANGELOG
type: note
---

# Changelog

## Unreleased — Switch panel and battle team builder fixes

- Add **V** for the in-battle switch panel and **N** for the pre-battle Team Builder, including English/Spanish control labels and persistent switch-panel visibility.
- Determine singles/doubles recommendations from active opponent slots, not the opponent's bench size.
- Calculate switches exclusively from immutable battle snapshots; never access live Minecraft/Cobblemon state from the worker thread.
- Invalidate switch recommendations when the active Pokémon, bench HP/PP, moves, opponent, turn or field conditions change.
- Use real field conditions for outgoing/incoming damage and block lethal entries while the active Pokémon is alive, while keeping forced replacements available after a faint.
- Give the switch panel independent position, scale and persistence instead of sharing the Raid Advisor layout; **F8** resets it independently.
- Resize the main HUD, switch panel, Raid Advisor, Team Lab and Team Builder by dragging any of their four visible corner handles; keep wheel and **+ / −** as accessibility alternatives.
- Limit the Team Builder list to the current 3/4-member page, move the title below its action buttons and show details in the full right column without negative widths or doubles overflow.
- Add regression tests for active-count formats, duplicate species, fainted Pokémon, real weather, lethal/forced entries, cache invalidation and four-corner resizing.

## 1.6.0 — Expert library and opt-in local learning

- Expand the offline competitive library to **1,378 sets** with alternatives by species, format and role; retain `source`, `format` and `setName` metadata and Smogon/Showdown attribution.
- Add `tools/import_competitive_sets.py` to regenerate sets and **368 move definitions** from public Showdown data; generated resources work fully offline.
- Show strategy cards, source and alternative-set counts in raids and Team Lab without presenting a suggested set as the opponent's exact set.
- Add **L** opt-in local learning for observed move/switch frequencies, persisted in `config/battleadvisor/learning.json`; disabled by default, no personal data and no uploads.
- Blend bounded local move/switch priors into opponent predictions and label them `local`.
- Add Amoonguss, Reuniclus, Dragonite, Corviknight, Excadrill, Snorlax, Skarmory and Blissey strategy cards; Seismic Toss uses level damage and Psyshock targets physical Defence.
- Validate the complete expert library, persistence, new mechanics and Cobblemon 1.6/1.7/1.8 compatibility.

## 1.5.0 — Guided tactical decisions and accessible panels

- Show up to three explainable actions — attack, switch and support/alternative — with a tactical 0–100 rating that is explicitly not a win probability.
- Add a persistent **B** beginner/detailed toggle with plain-language effectiveness, recommendation and party/PC location explanations.
- Add independent free positioning and 40%-300% zoom to the raid advisor; drag and scroll directly over the panel.
- Make the whole Team Lab scalable, including widgets and text, with matching logical mouse coordinates, header dragging, list scrolling and details/header zoom.
- Reset the battle HUD, raid advisor and Team Lab together with **F8**; show zoom percentages in panel headers.
- Select support moves by current value (screens, recovery, Protect or setup) instead of always prioritizing healing.
- Clean Java diagnostics: remove unused helpers and replace the deprecated URL constructor with URI-based creation.
- Add a Cobblemon 1.6/1.7/1.8 registry compatibility adapter for instance-vs-static API differences; compile-checked against 1.6.1, 1.7.3 and 1.8.4.
- Add beginner/action-option/layout regression tests and update the Playwright HUD contract for three actions.

## 1.4.2 — Free HUD placement and real zoom

- Remove viewport clamping and the old ±500 offset saturation so the HUD stays exactly where it is dropped, even partly or fully off-screen.
- Add **F8** to recover a centered 100% HUD after moving it out of reach.
- Add a real **40%-300%** zoom range without shrinking the logical panel to fit the viewport; zoom preserves the panel center and shows the current percentage in the header.
- Keep mouse-wheel zoom and add rebindable **+ / −** scale controls plus keypad support and an F8 reset binding.
- Add pure layout regression tests for zoom in, zoom out and scale limits.

## 1.4.1 — Raid boss identity card

- Show the detected raid boss's real sprite, localized name and types beside the lobby silhouette so players do not need to recognize the black model.
- Keep the identity card below the boss model and above the combat rules; leave the player list and raid advisor panel unobstructed.
- Reuse the asynchronous PokeAPI sprite cache with an initial fallback while the portrait downloads.
- Add a layout regression test for the lobby identity card.

## 1.4.0 — Tactical decisions, raids and synchronized data

- Show boss weaknesses, resistances and immunities in the raid side panel and Team Lab.
- Add a clickable **Mejor PC** strip with the exact box/slot and a clear PC synchronization status.
- Label Team Lab moves as `MEJOR`, `OPCIÓN`, `EVITA`, `NO USAR` or `APOYO`, and show incoming boss-STAB effectiveness.
- Never select a zero-damage/immune attack as the best damaging option, including Choice-locked moves and opponents with zero PP.
- Compare attacking versus switching with real damage, incoming-entry risk and estimated turns to KO, including the turn spent switching; explain when a harder-hitting bench Pokémon would not accelerate the KO.
- Block living-active switches that would faint on entry from an attack, hazards or both; keep forced replacements after a faint available.
- Add Kangaskhan and Mega Kangaskhan sets, exact base/mega separation and form/display-name fallback without assigning Mega data to unrelated forms.
- Model Parental Bond's Gen 7+ second hit as a 1.75x total damage estimate.
- Keep Reflect and Light Screen expiry timers independent and show field effects, likely attack and possible opponent switch simultaneously.
- Predict possible opponent switches only from the roster synchronized by Cobblemon, clearly labelled as a possibility rather than a server decision.
- Prefer the live Cobblemon move registry over the local fallback so datapacks/addons and server-modified move data win.
- Add regression tests for immunity, switch tempo, Mega Kangaskhan, opponent switch hints and single/dual-type matchup guides.

## 1.3.1 — PC box and slot locations

- Show each recommended Pokémon's real PC box and slot (`C3-H12`) and party slot (`E2`) in the raid side panel and Team Lab.
- Distinguish multiple copies of the same species by their exact storage location.

## 1.3.0 — Automatic raid lobby advisor

- Reverse-engineered DiosesMon's `RaidsClientState` through a reflection-only bridge; no server modification or compile-time dependency on the proprietary mod.
- Detect raid species, aspects, types and star rating directly in the lobby.
- Render an automatic side panel with the top three party/PC Pokémon, best move, effectiveness and damage.
- Added asynchronous recommendation computation and a render-thread-safe PokeAPI sprite cache with initials fallback.
- Team Lab now inherits the raid target automatically, shows ranked cards and clearer 1-2-3 guidance.
- Localize ability translation keys such as `cobblemon.ability.blaze` instead of displaying raw identifiers.

## 1.2.0 — Team Lab, raids and battle reliability

### Battle fixes from real DiosesMon matches
- Resolve the active party Pokémon across switches/faints by UUID, species and display name; never recommend switching into the already-active Pokémon.
- Force a living-bench recommendation after a faint, but suppress impossible switches in raids, 1v1 and trapping effects.
- Infer abilities from the real Cobblemon form (including Levitate), honor revealed abilities and Mold Breaker/Turboblaze/Teravolt.
- Estimate opponent HP from species/level when only a ratio is exposed, fixing `999%+` damage.
- Parse Spanish field-effect lines correctly and avoid treating the player name in a target as a player move.

### Advanced tracking
- Show exact player PP and estimated opponent PP, use counts, last move and Choice repetition; never recommend a zero-PP move.
- Index every Cobblemon/addon ability and remember revealed abilities per species.
- Add an honest next-move probability estimate using damage, accuracy, priority, PP, history and Choice items.
- Allow target cycling with G/right-click for doubles and multi battles.

### Team Lab and controls
- Add the P-key Wikipad-inspired Team Lab for party/PC recommendations against one or two boss types.
- Rank candidates with real moves and defensive matchups; inspect four-move damage details.
- Make H work inside Cobblemon screens; add HUD dragging, scroll scaling and persistent layout.
- Expand curated sets to 41 and keep 44 JUnit tests green.

## 1.1.0 — DiosesMon competitive update

### Compatibility
- Targeted the real DiosesMon Lite stack: Cobblemon 1.7.3, Mega Showdown 1.8.4 and Fabric API 0.116.13.
- Added a cross-version party/display-name adapter; source compiles against Cobblemon 1.6.1, 1.7.3 and 1.8.4.
- Added mod icon, MIT license, dependency bounds and GitHub Actions build.

### Tactical engine
- Recompute opponent EV/IV/nature spreads at the actual battle level for DiosesMon gym caps and Battle Tower floors.
- Track Choice locks, move priority, Tailwind, Trick Room, terrains and entry hazards.
- Expire weather, screens, Tailwind, Trick Room and terrains; handle weather-ending messages.
- Exclude revealed status moves from offensive threat types.
- Resolve curated set moves through MoveResolver and mark unknown sets/moves honestly.
- Generate an estimated STAB threat model for unknown species and fusions.

### Content and HUD
- Expanded curated sets from 15 to 40, including Mega Showdown forms and Gen 9/DiosesMon staples.
- Prevented form-specific sets from overwriting their base species.
- Added configurable anchor, scale, opacity and compact mode through `config/battleadvisor.json`.
- Persist the H toggle, show field effects, rival level and `SET ?` confidence badge.

### Verification
- 35 JUnit tests pass against Cobblemon 1.7.3.
- Playwright/Motion preview updated for the 160px panel and field-effects row.