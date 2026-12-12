#!/usr/bin/env python3
"""Import public Showdown sets into Battle Advisor's offline JSON resources.

Run with Python 3.11+ from any directory. Network is needed only when updating
resources; the generated mod itself never calls these endpoints in combat.
"""
from __future__ import annotations

import json
import unicodedata
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT / "src" / "main" / "resources" / "assets" / "battleadvisor" / "data"
SETS_PATH = DATA_DIR / "competitive_sets.json"
MOVES_PATH = DATA_DIR / "move_data.json"
BASE_URL = "https://play.pokemonshowdown.com/data"
FORMATS = ("gen9ou", "gen9doublesou", "gen7ou", "gen9ru", "gen9uu", "gen9nu")
USER_AGENT = "BattleAdvisor-SetImporter/1.0 (+offline mod resource update)"


def scalar(value):
    while isinstance(value, list):
        value = value[0] if value else ""
    return value


def slug(value) -> str:
    value = scalar(value)
    if value is None:
        return ""
    if isinstance(value, bool):
        return str(value).lower()
    text = unicodedata.normalize("NFKD", str(value))
    text = "".join(character for character in text if not unicodedata.combining(character))
    return "".join(character for character in text.lower() if character.isalnum())


def fetch_json(url: str):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=45) as response:
        return json.load(response)


def stat_map(source, fallback=0):
    result = {key: fallback for key in ("hp", "atk", "def", "spa", "spd", "spe")}
    if isinstance(source, dict):
        for key in result:
            if key in source:
                try:
                    result[key] = int(scalar(source[key]))
                except (TypeError, ValueError):
                    pass
    return result


def convert_set(species_name, set_name, raw_set, source, format_id, pokedex):
    species_key = slug(species_name)
    species = pokedex.get(species_key)
    if species is None:
        return None
    raw_moves = raw_set.get("moves", [])
    moves = [slug(move) for move in raw_moves[:4]]
    if len(moves) != 4 or any(not move for move in moves):
        return None
    source_label = "Smogon dex" if source == "dex" else "Showdown stats"
    return {
        "species": species_key,
        "displayName": species.get("name", species_name),
        "types": [str(value).lower() for value in species.get("types", ["normal"])],
        "level": int(raw_set.get("level", 100)),
        "ability": slug(raw_set.get("ability")),
        "item": slug(raw_set.get("item")),
        "nature": slug(raw_set.get("nature")) or "serious",
        "evs": stat_map(raw_set.get("evs")),
        "baseStats": stat_map(species.get("baseStats"), 100),
        "moves": moves,
        "aliases": [species_key],
        "setName": set_name,
        "role": "",
        "strategy": "",
        "source": source_label,
        "format": format_id,
    }


def main() -> None:
    print("Downloading pokedex, moves and set formats...")
    pokedex = fetch_json(f"{BASE_URL}/pokedex.json")
    move_registry = fetch_json(f"{BASE_URL}/moves.json")
    with SETS_PATH.open(encoding="utf-8") as handle:
        document = json.load(handle)
    merged = document.get("sets", {})
    fingerprints = {
        (slug(data.get("species")), data.get("format", ""), data.get("setName", ""), data.get("source", ""))
        for data in merged.values()
    }
    used_moves = set()
    imported = 0
    skipped_existing = 0
    skipped_invalid = 0

    for format_id in FORMATS:
        payload = fetch_json(f"{BASE_URL}/sets/{format_id}.json")
        for source in ("dex", "stats"):
            for species_name, sets in payload.get(source, {}).items():
                for set_name, raw_set in sets.items():
                    fingerprint = (slug(species_name), format_id, set_name,
                                   "Smogon dex" if source == "dex" else "Showdown stats")
                    if fingerprint in fingerprints:
                        skipped_existing += 1
                        continue
                    converted = convert_set(species_name, set_name, raw_set, source, format_id, pokedex)
                    if converted is None:
                        skipped_invalid += 1
                        continue
                    source_key = "dex" if source == "dex" else "stats"
                    key = f"{converted['species']}__{format_id}__{slug(set_name)}__{source_key}"
                    if key in merged:
                        skipped_existing += 1
                        continue
                    merged[key] = converted
                    fingerprints.add(fingerprint)
                    used_moves.update(converted["moves"])
                    imported += 1
        print(f"{format_id}: {imported} imported sets so far")

    generated_moves = []
    for move_id in sorted(used_moves):
        info = move_registry.get(move_id)
        if info is None:
            print(f"WARNING: move not found in registry: {move_id}")
            continue
        accuracy = info.get("accuracy", -1)
        if isinstance(accuracy, bool):
            accuracy = -1
        generated_moves.append({
            "id": move_id,
            "displayName": info.get("name", move_id),
            "displayNameEs": info.get("name", move_id),
            "type": str(info.get("type", "normal")).lower(),
            "category": str(info.get("category", "Status")).upper(),
            "power": int(info.get("basePower", 0)),
            "accuracy": int(accuracy),
            "priority": int(info.get("priority", 0)),
        })

    DATA_DIR.mkdir(parents=True, exist_ok=True)
    with SETS_PATH.open("w", encoding="utf-8") as handle:
        json.dump({"sets": merged}, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    with MOVES_PATH.open("w", encoding="utf-8") as handle:
        json.dump(generated_moves, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(json.dumps({
        "imported": imported,
        "skippedExisting": skipped_existing,
        "skippedInvalid": skipped_invalid,
        "totalSets": len(merged),
        "generatedMoves": len(generated_moves),
    }, indent=2))


if __name__ == "__main__":
    main()
