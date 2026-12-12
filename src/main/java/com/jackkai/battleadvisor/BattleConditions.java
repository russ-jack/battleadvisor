package com.jackkai.battleadvisor;

/**
 * Field state that changes damage, speed and switch scoring.
 *
 * <p>All values default to neutral. The tracker updates this record from
 * battle-log messages and clears temporary effects when their turn count
 * expires. Keeping expiry in the tracker (and not in the record) keeps the
 * engine deterministic: a snapshot always describes the field exactly as it is
 * at that turn.</p>
 */
public record BattleConditions(
    Weather weather,
    boolean reflectOnPlayer,
    boolean lightScreenOnPlayer,
    boolean reflectOnOpponent,
    boolean lightScreenOnOpponent,
    boolean tailwindOnPlayer,
    boolean tailwindOnOpponent,
    boolean trickRoom,
    Terrain terrain,
    int stealthRockOnPlayer,
    int stealthRockOnOpponent,
    int spikesOnPlayer,
    int spikesOnOpponent,
    boolean stickyWebOnPlayer,
    boolean stickyWebOnOpponent
) {
    public static final BattleConditions CLEAR = new BattleConditions(
        Weather.NONE,
        false, false, false, false,
        false, false, false, Terrain.NONE,
        0, 0, 0, 0,
        false, false
    );

    /** Backwards-compatible constructor for the original five field values. */
    public BattleConditions(
        Weather weather,
        boolean reflectOnPlayer,
        boolean lightScreenOnPlayer,
        boolean reflectOnOpponent,
        boolean lightScreenOnOpponent
    ) {
        this(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            false, false, false, Terrain.NONE,
            0, 0, 0, 0,
            false, false
        );
    }

    public enum Weather {
        NONE("—"),
        SUN("Sol"),
        RAIN("Lluvia"),
        SAND("Arena"),
        SNOW("Nieve");

        private final String displayEs;

        Weather(String displayEs) {
            this.displayEs = displayEs;
        }

        public String displayEs() {
            return displayEs;
        }
    }

    public enum Terrain {
        NONE("—"),
        ELECTRIC("Campo Eléctrico"),
        GRASSY("Campo de Hierba"),
        PSYCHIC("Campo Psíquico"),
        MISTY("Campo de Niebla");

        private final String displayEs;

        Terrain(String displayEs) {
            this.displayEs = displayEs;
        }

        public String displayEs() {
            return displayEs;
        }
    }

    public BattleConditions withWeather(Weather newWeather) {
        return new BattleConditions(
            newWeather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    public BattleConditions withScreens(boolean playerReflect, boolean playerLightScreen, boolean opponentReflect, boolean opponentLightScreen) {
        return new BattleConditions(
            weather,
            playerReflect, playerLightScreen, opponentReflect, opponentLightScreen,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    public BattleConditions withTailwind(boolean playerSide, boolean active) {
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            playerSide ? active : tailwindOnPlayer,
            playerSide ? tailwindOnOpponent : active,
            trickRoom, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    public BattleConditions withTrickRoom(boolean active) {
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, active, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    public BattleConditions withTerrain(Terrain newTerrain) {
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, newTerrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    /** Adds one layer of Stealth Rock to the selected side. */
    public BattleConditions withStealthRock(boolean playerSide) {
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, terrain,
            playerSide ? 1 : stealthRockOnPlayer,
            playerSide ? stealthRockOnOpponent : 1,
            spikesOnPlayer, spikesOnOpponent,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    /** Adds one layer of Spikes (maximum three) to the selected side. */
    public BattleConditions withSpikes(boolean playerSide) {
        int playerLayers = playerSide ? Math.min(3, spikesOnPlayer + 1) : spikesOnPlayer;
        int opponentLayers = playerSide ? spikesOnOpponent : Math.min(3, spikesOnOpponent + 1);
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent,
            playerLayers, opponentLayers,
            stickyWebOnPlayer, stickyWebOnOpponent
        );
    }

    public BattleConditions withStickyWeb(boolean playerSide) {
        return new BattleConditions(
            weather,
            reflectOnPlayer, lightScreenOnPlayer, reflectOnOpponent, lightScreenOnOpponent,
            tailwindOnPlayer, tailwindOnOpponent, trickRoom, terrain,
            stealthRockOnPlayer, stealthRockOnOpponent, spikesOnPlayer, spikesOnOpponent,
            playerSide ? true : stickyWebOnPlayer,
            playerSide ? stickyWebOnOpponent : true
        );
    }

    public boolean tailwind(boolean playerSide) {
        return playerSide ? tailwindOnPlayer : tailwindOnOpponent;
    }

    public int stealthRock(boolean playerSide) {
        return playerSide ? stealthRockOnPlayer : stealthRockOnOpponent;
    }

    public int spikes(boolean playerSide) {
        return playerSide ? spikesOnPlayer : spikesOnOpponent;
    }

    public boolean stickyWeb(boolean playerSide) {
        return playerSide ? stickyWebOnPlayer : stickyWebOnOpponent;
    }

    public static BattleConditions clear() {
        return CLEAR;
    }
}
