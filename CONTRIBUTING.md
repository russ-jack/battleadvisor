---
permalink: jakyri/battleadvisor/contributing
title: CONTRIBUTING
type: note
---

# Contributing to Battle Advisor Pro

Thank you for your interest in contributing! This guide will help you get started.

---

## 🚀 Quick Start

1. **Fork** the repository
2. **Clone** your fork: `git clone https://github.com/YOUR_USERNAME/battleadvisor.git`
3. **Create a branch**: `git checkout -b feature/your-feature-name`
4. **Make your changes**
5. **Test**: `./gradlew test`
6. **Commit**: `git commit -m "Add your feature"`
7. **Push**: `git push origin feature/your-feature-name`
8. **Create a Pull Request**

---

## 📋 Ways to Contribute

### 1. Add More Pokemon Data

**Files to edit:**
- `VGCSetDatabase.java` - VGC/Doubles sets
- `CompetitiveSetDatabase.java` - Singles sets
- `SmogonDataProvider.java` - Usage statistics
- `EggMoveDatabase.java` - Egg moves and inheritance

**Example - Adding a new VGC set:**
```java
add("garchomp", new VGCSet(
    "garchomp", "VGC Attacker",
    "Jolly", "Rough Skin", "Life Orb",
    perfect(), evs(0, 252, 0, 0, 4, 252),
    List.of("Earthquake", "Dragon Claw", "Rock Slide", "Protect"),
    "Attacker", "standard",
    true, false, false, false, false,
    "Steel", "Whimsicott",
    "EQ spread + Dragon Claw. Tera Steel for Fairy/Ice resist."
));
```

**Data sources:**
- [Smogon](https://www.smogon.com/dex/sv/pokemon/)
- [Pikalytics](https://www.pikalytics.com/)
- [Pokemon Showdown](https://play.pokemonshowdown.com/)

### 2. Add Pro Patterns

**File to edit:** `ProPlaybook.java`

**Example - Adding a new pattern:**
```java
new PlayPattern(
    "Contra Kingambit Sucker Punch",
    "Kingambit usa Sucker Punch",
    "Usar un movimiento de estado O cambiar",
    "Sucker Punch solo funciona si el rival usa un movimiento de daño.",
    "Si usas un movimiento de estado, Sucker Punch falla",
    "MEDIO - Sucker Punch es predecible pero peligroso"
)
```

**Pattern sources:**
- VGC guides on Nugget Bridge
- Singles guides on Smogon
- Tournament footage analysis

### 3. Improve UI/UX

**Files to edit:**
- `TeamOptimizerScreen.java`
- `BreedingScreen.java`
- `StatsScreen.java`
- `UI.java`

**Guidelines:**
- Keep the dark theme with gold accents
- Use `UI.fit()` for text truncation
- Add proper padding (16px recommended)
- Test with different screen sizes
- Ensure scroll works for long content

### 4. Fix Bugs

**Before submitting:**
1. Reproduce the bug
2. Write a test that fails
3. Fix the bug
4. Verify the test passes
5. Ensure all other tests pass

**Common issues:**
- NullPointerException in static initializers
- UI coordinate issues (use panelX/panelY)
- Memory leaks (avoid raw threads)
- Silent exceptions (use ModLogger)

### 5. Add Features

**Before starting:**
1. Open an issue to discuss the feature
2. Get feedback from maintainers
3. Follow the existing code style
4. Add tests for your feature
5. Update README with the new feature

**Feature ideas:**
- More Pokemon in databases
- More pro patterns
- Better UI components
- Performance improvements
- New analysis tools

---

## 🧪 Testing

### Run all tests
```bash
./gradlew test
```

### Run specific test
```bash
./gradlew test --tests TeamOptimizerEngineTest
```

### Add new tests
**File:** `src/test/java/com/jackkai/battleadvisor/YourTest.java`

**Example:**
```java
@Test
void testNewFeature() {
    // Arrange
    var input = createTestData();
    
    // Act
    var result = YourClass.yourMethod(input);
    
    // Assert
    assertEquals(expected, result);
}
```

**Test guidelines:**
- Use descriptive test names
- Test edge cases (empty lists, null values, extreme values)
- Mock external dependencies (Minecraft, Cobblemon)
- Keep tests fast (< 1 second each)

---

## 📝 Code Style

### Java
- Use **records** for immutable data classes
- Use **static factory methods** for object creation
- Use **Optional** for nullable returns
- Use **Stream API** for collections
- Use **var** for local variables when type is obvious

### Naming
- **Classes**: PascalCase (e.g., `TeamOptimizerEngine`)
- **Methods**: camelCase (e.g., `generateTeams`)
- **Constants**: UPPER_SNAKE_CASE (e.g., `MAX_COMBINATIONS`)
- **Packages**: lowercase (e.g., `com.jackkai.battleadvisor`)

### Comments
- **Javadoc** for public methods and classes
- **Inline comments** for complex logic
- **TODO comments** for future improvements

### Example
```java
/**
 * Generates optimal teams from player's Pokemon collection.
 * 
 * @param playerPokemon List of Pokemon to consider
 * @param format Battle format (Singles/Doubles)
 * @param meta Meta tier (OU, VGC, etc.)
 * @param maxTeams Maximum teams to generate
 * @return List of optimized teams, sorted by score
 */
public static List<OptimizedTeam> generateTeams(
        List<PokemonView> playerPokemon,
        Format format,
        Meta meta,
        int maxTeams) {
    
    // Filter viable Pokemon
    List<PokemonView> viable = playerPokemon.stream()
        .filter(TeamOptimizerEngine::isViableForCompetitive)
        .collect(Collectors.toList());
    
    // ... rest of implementation
}
```

---

## 🐛 Bug Reports

### Before reporting
1. Check if the bug is already reported
2. Try to reproduce with latest version
3. Gather error logs from `.minecraft/logs/latest.log`

### Include in your report
- **Minecraft version**: 1.21.1
- **Cobblemon version**: 1.7.3
- **Battle Advisor version**: 1.7.0
- **Error log**: Full stack trace
- **Steps to reproduce**: Detailed steps
- **Expected behavior**: What should happen
- **Actual behavior**: What actually happens

### Example
```
**Bug**: NullPointerException when opening Team Optimizer

**Environment**:
- Minecraft: 1.21.1
- Cobblemon: 1.7.3
- Battle Advisor: 1.7.0

**Steps**:
1. Open game with Diosesmon Lite
2. Press O for Team Optimizer
3. Game crashes

**Error**:
```
java.lang.NullPointerException: moveRowAlphas[i] is null
    at BattleAdvisorHud.updateAnimations(BattleAdvisorHud.java:770)
```

**Expected**: Team Optimizer opens without crashing
```

---

## 💡 Feature Requests

### Before requesting
1. Check if the feature is already requested
2. Consider if it fits the project's scope
3. Think about implementation complexity

### Include in your request
- **Feature description**: What you want
- **Use case**: Why it's useful
- **Example**: How it would work
- **Alternatives**: Other ways to achieve the same

### Example
```
**Feature**: Add speed tier calculator to battle HUD

**Use case**: Players need to know speed matchups in real-time during battles

**Example**:
```
RIVAL: Garchomp (Scarf probable)
Your speed: 102 → 153 (Scarf)
Opponent speed: 102 → 153 (Scarf)
⚠️ Speed tie - 50% chance to move first
```

**Alternatives**: Could also show in a separate panel instead of HUD
```

---

## 📞 Getting Help

- **GitHub Issues**: For bugs and feature requests
- **GitHub Discussions**: For questions and general discussion
- **Code Review**: For feedback on your PR

---

## 🏆 Recognition

Contributors will be:
- Listed in the README
- Credited in release notes
- Given recognition in the community

---

**Thank you for contributing to Battle Advisor Pro!** 🎮
