---
permalink: jakyri/battleadvisor/readme
title: README
type: note
---

# Battle Advisor Pro 🎮

**Professional competitive Pokemon advisor for Cobblemon (Diosesmon Oficial - Lite)**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green.svg)](https://www.minecraft.net/)
[![Cobblemon](https://img.shields.io/badge/Cobblemon-1.7.3-blue.svg)](https://www.cobblemon.com/)
[![Fabric](https://img.shields.io/badge/Fabric-0.16.10-orange.svg)](https://fabricmc.net/)

---

## 🎯 Features

### 🏆 Team Optimizer Pro (Key: O)
- **Real Pokemon Data**: Uses your actual Pokemon with real IVs, EVs, natures, abilities
- **Smart Role Detection**: Automatically detects roles (Sweeper, Wall, Support, Speed Control)
- **Trick Room Support**: Accepts 0 Spe IV Pokemon for Trick Room teams
- **Competitive Database**: 85+ Pokemon with real Smogon/Showdown usage data
- **Team Synergy Score**: Honest team evaluation (not fake winrates)
- **Showdown Export**: Copy teams to Pokemon Showdown format

### 🥚 Breeding Advisor (Key: B)
- **Ideal IVs**: 0 Spe for Trick Room, 0 Atk for special attackers
- **Nature Recommendations**: Primary + 3 alternatives with explanations
- **EV Spreads**: With reasoning for each spread
- **Egg Moves**: With father lists for inheritance
- **Move Alternatives**: When ideal moves unavailable
- **Step-by-Step Guide**: Clear instructions on what to breed and why

### ⚡ Speed Tier Calculator
- **Dynamic Calculation**: Scarf, Tailwind, Trick Room, boosts, paralysis
- **Weather Abilities**: Swift Swim, Chlorophyll, Sand Rush, Slush Rush
- **Real-time Comparison**: See who outspeeds who with all modifiers

### 🎯 Damage Calculator
- **Complete Modifiers**: Items, abilities, field effects, STAB, effectiveness
- **Defensive Berries**: Yache, Occa, Passho, etc.
- **Field Effects**: Reflect, Light Screen, Aurora Veil
- **Weather/Terrain**: Rain, Sun, Sand, Snow, Grassy/Electric/Psychic/Misty
- **Detailed Breakdown**: See all applied modifiers

### 📊 Matchup Analysis
- **Meta Archetypes**: Rain, Sun, Sand, Snow, Trick Room, Tailwind, Psy Spam, etc.
- **Threat Detection**: Specific threats from each archetype
- **Counter Advice**: How to handle each archetype
- **Gameplan**: Specific strategy against each archetype

### 🔮 Opponent Set Detection
- **Smogon Data**: Real usage statistics from Showdown
- **Set Prediction**: Based on revealed moves, items, abilities
- **Probability Calculation**: Most likely sets with percentages
- **Counter Recommendations**: How to counter predicted sets

### 📖 Pro Playbook
- **50+ Documented Patterns**: From VGC/Singles guides
- **Situational Advice**: Fake Out, TR, Tailwind, Weather, Setup, Priority, etc.
- **Professional Strategies**: What champions actually do
- **Risk Assessment**: Each pattern with risk level

### 📈 Battle History & Stats
- **Win/Loss Tracking**: Persistent across sessions
- **Pokemon Usage Stats**: Most used Pokemon with winrates
- **Streak Tracking**: Current and best streaks
- **Recent Battles**: Last 100 battles with details

### 🎨 Professional UI
- **CSS-style Cards**: Modern design with shadows and borders
- **Pokemon Sprites**: From PokeAPI (with fallback)
- **Visual Stats**: Colored bars for HP, Atk, Def, SpA, SpD, Spe
- **Smooth Animations**: Spring physics, staggered entrances, particle effects
- **Scroll Support**: For long content

---

## 🎮 Keybinds

| Key | Function |
|-----|----------|
| **H** | Toggle Battle HUD |
| **G** | Cycle Opponent Target (Doubles) |
| **P** | Team Lab (Full Analysis) |
| **K** | Toggle Switch Advisor |
| **O** | Team Optimizer Pro |
| **B** | Breeding Advisor |

---

## 📦 Installation

### Requirements
- **Minecraft**: 1.21.1
- **Fabric Loader**: 0.16.10+
- **Cobblemon**: 1.7.3+1.21.1
- **Fabric API**: 0.116.13+
- **Fabric Language Kotlin**: 1.13.12+

### Steps
1. Download `battleadvisor-1.7.0-kass.jar` from [Releases](https://github.com/russ-jack/battleadvisor/releases)
2. Place in your `mods` folder
3. Launch Minecraft with Diosesmon Oficial - Lite
4. Press **O** for Team Optimizer or **B** for Breeding Advisor

---

## 🛠️ Building from Source

### Prerequisites
- **Java**: 21+
- **Gradle**: 8.11+

### Build
```bash
# Clone the repository
git clone https://github.com/russ-jack/battleadvisor.git
cd battleadvisor

# Build
./gradlew build

# The JAR will be in build/libs/
```

### Test
```bash
./gradlew test
```

**Current Status**: 102/102 tests passing ✅

---

## 📊 Data Sources

This mod uses **REAL competitive data**, not invented:

- **Smogon**: Sets, analysis, speed tiers, strategies
- **Pokemon Showdown**: Usage statistics, move probabilities
- **Pikalytics**: VGC usage data
- **PokeAPI**: Sprites, base stats
- **Pro Playbook**: Documented patterns from VGC/Singles guides

---

## 🗂️ Project Structure

```
battleadvisor/
├── src/main/java/com/jackkai/battleadvisor/
│   ├── BattleAdvisorClient.java          # Client entrypoint
│   ├── BattleAdvisorHud.java             # Battle HUD
│   ├── TeamOptimizerScreen.java          # Team Optimizer UI
│   ├── TeamOptimizerEngine.java          # Team generation engine
│   ├── BreedingScreen.java               # Breeding Advisor UI
│   ├── BreedingAdvisor.java              # Breeding recommendations
│   ├── SpeedTierCalculator.java          # Dynamic speed tiers
│   ├── DamageCalculator.java             # Complete damage calc
│   ├── MatchupMatrix.java                # Meta matchup analysis
│   ├── OpponentSetDetector.java          # Set prediction
│   ├── SmogonDataProvider.java           # Real usage data
│   ├── ProPlaybook.java                  # Documented patterns
│   ├── VGCSetDatabase.java               # VGC sets
│   ├── CompetitiveSetDatabase.java       # Singles sets
│   ├── EggMoveDatabase.java              # Egg moves & inheritance
│   ├── JsonSetLoader.java                # JSON data loader
│   ├── ModLogger.java                    # Centralized logging
│   └── ... (50+ more classes)
├── src/main/resources/
│   ├── assets/battleadvisor/
│   │   ├── data/                         # JSON data files
│   │   └── lang/                         # Translations
│   └── fabric.mod.json                   # Mod metadata
├── src/test/java/                        # Unit tests
├── build.gradle                          # Build config
├── gradle.properties                     # Versions
└── README.md                             # This file
```

---

## 🤝 Contributing

**We welcome contributions!** Here's how you can help:

### Adding More Pokemon
1. Edit `VGCSetDatabase.java` or `CompetitiveSetDatabase.java`
2. Add sets with real Smogon data
3. Include: nature, ability, item, EVs, IVs, moves, notes

### Adding More Patterns
1. Edit `ProPlaybook.java`
2. Add documented patterns from VGC/Singles guides
3. Include: situation, action, response, reasoning, risk level

### Adding Usage Data
1. Edit `SmogonDataProvider.java`
2. Add Pokemon with real Showdown usage percentages
3. Include: usage %, common sets, move/item/ability usage

### Improving UI
1. Edit `TeamOptimizerScreen.java` or `BreedingScreen.java`
2. Follow existing design patterns
3. Test with different screen sizes

### Adding Features
1. Create new class in `src/main/java/com/jackkai/battleadvisor/`
2. Follow existing code style
3. Add tests in `src/test/java/`
4. Update README with new feature

### Reporting Bugs
1. Open an [Issue](https://github.com/russ-jack/battleadvisor/issues)
2. Include: Minecraft version, Cobblemon version, error log
3. Describe: what happened, what you expected, steps to reproduce

---

## 📝 Changelog

### v1.7.0 (Current)
- ✅ Fixed NullPointerException in BattleAdvisorHud
- ✅ Fixed UI coordinate issues (centered panels)
- ✅ Added clear breeding steps and explanations
- ✅ Expanded Smogon data (85+ Pokemon)
- ✅ Expanded Pro Playbook (50+ patterns)
- ✅ Real damage calculator with all modifiers
- ✅ Dynamic speed tier calculator
- ✅ Opponent set detection with real data
- ✅ Matchup matrix against meta archetypes
- ✅ JSON data loader (user-editable)
- ✅ Centralized logging (no more silent catches)
- ✅ 102 tests passing

### v1.6.0
- Initial release with basic features

---

## 📄 License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- **Smogon**: For years of competitive analysis and data
- **Pokemon Showdown**: For usage statistics and battle data
- **Pikalytics**: For VGC usage statistics
- **Cobblemon Team**: For the amazing Pokemon mod
- **Diosesmon**: For the modpack that inspired this project
- **VGC Community**: For documented strategies and patterns

---

## 📞 Contact

- **GitHub**: [russ-jack/battleadvisor](https://github.com/russ-jack/battleadvisor)
- **Issues**: [Report a bug](https://github.com/russ-jack/battleadvisor/issues)
- **Discussions**: [Join the discussion](https://github.com/russ-jack/battleadvisor/discussions)

---

**Made with ❤️ for the competitive Pokemon community**
