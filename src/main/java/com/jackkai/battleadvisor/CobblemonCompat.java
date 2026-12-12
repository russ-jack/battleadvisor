package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.api.abilities.Abilities;
import com.cobblemon.mod.common.api.abilities.AbilityTemplate;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.Moves;
import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.Species;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Registry calls shared by Cobblemon 1.6 (instance methods) and 1.7+/1.8
 * (static methods). Reflection keeps one source tree and one jar compatible
 * without calling a method with the wrong static qualifier in either API.
 */
final class CobblemonCompat {
    private CobblemonCompat() {
    }

    static MoveTemplate moveByName(String name) throws ReflectiveOperationException {
        return (MoveTemplate) Moves.class.getMethod("getByName", String.class).invoke(Moves.INSTANCE, name);
    }

    @SuppressWarnings("unchecked")
    static List<MoveTemplate> allMoves() throws ReflectiveOperationException {
        return (List<MoveTemplate>) Moves.class.getMethod("all").invoke(Moves.INSTANCE);
    }

    @SuppressWarnings("unchecked")
    static List<AbilityTemplate> allAbilities() throws ReflectiveOperationException {
        return (List<AbilityTemplate>) Abilities.class.getMethod("all").invoke(Abilities.INSTANCE);
    }

    static Species speciesByName(String name) throws ReflectiveOperationException {
        return (Species) PokemonSpecies.class.getMethod("getByName", String.class).invoke(PokemonSpecies.INSTANCE, name);
    }

    static Species speciesByIdentifier(ResourceLocation identifier) throws ReflectiveOperationException {
        return (Species) PokemonSpecies.class.getMethod("getByIdentifier", ResourceLocation.class)
            .invoke(PokemonSpecies.INSTANCE, identifier);
    }
}
