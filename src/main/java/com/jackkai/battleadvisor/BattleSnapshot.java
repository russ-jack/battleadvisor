package com.jackkai.battleadvisor;

import java.util.List;

/** Immutable snapshot of the relevant parts of a Cobblemon battle. */
public record BattleSnapshot(
    PokemonView playerActive,
    List<PokemonView> playerBench,
    PokemonView opponentActive,
    OpponentMemory memory,
    BattleConditions conditions,
    int turn,
    long capturedAt,
    String lockedMoveId,
    boolean switchAllowed,
    List<PokemonView> opponentBench
) {
    /** Backwards-compatible snapshot with normal switching rules. */
    public BattleSnapshot(
        PokemonView playerActive,
        List<PokemonView> playerBench,
        PokemonView opponentActive,
        OpponentMemory memory,
        BattleConditions conditions,
        int turn,
        long capturedAt,
        String lockedMoveId
    ) {
        this(playerActive, playerBench, opponentActive, memory, conditions, turn, capturedAt, lockedMoveId, true, List.of());
    }

    /** Snapshot with switching rules but no synchronized opponent bench. */
    public BattleSnapshot(
        PokemonView playerActive,
        List<PokemonView> playerBench,
        PokemonView opponentActive,
        OpponentMemory memory,
        BattleConditions conditions,
        int turn,
        long capturedAt,
        String lockedMoveId,
        boolean switchAllowed
    ) {
        this(playerActive, playerBench, opponentActive, memory, conditions, turn, capturedAt, lockedMoveId,
            switchAllowed, List.of());
    }

    public BattleSnapshot {
        playerBench = playerBench == null ? List.of() : List.copyOf(playerBench);
        opponentBench = opponentBench == null ? List.of() : List.copyOf(opponentBench);
        memory = memory == null ? new OpponentMemory() : memory;
        conditions = conditions == null ? BattleConditions.CLEAR : conditions;
        lockedMoveId = TextUtils.normalize(lockedMoveId);
    }

    public boolean valid() {
        return playerActive != null && opponentActive != null && opponentActive.alive();
    }
}
