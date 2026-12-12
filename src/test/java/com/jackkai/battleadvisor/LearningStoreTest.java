package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LearningStoreTest {
    @TempDir
    Path tempDir;

    @Test
    void optInLearningPersistsMoveAndSwitchCounts() {
        Path file = tempDir.resolve("learning.json");
        LearningStore store = new LearningStore(file);
        store.setEnabled(false);
        store.recordMove("gengar", "Shadow Ball");
        assertEquals(0, store.moveCount("gengar", "shadowball"));

        store.setEnabled(true);
        store.recordMove("gengar", "Shadow Ball");
        store.recordMove("gengar", "Shadow Ball");
        store.recordMove("gengar", "Sludge Bomb");
        store.recordSwitch("gengar", "amoonguss");
        store.recordSwitch("gengar", "amoonguss");
        store.save();

        LearningStore loaded = new LearningStore(file);
        loaded.load();
        loaded.setEnabled(true);
        assertEquals(2, loaded.moveCount("gengar", "shadowball"));
        assertEquals(1, loaded.moveCount("gengar", "sludgebomb"));
        assertEquals(2, loaded.switchCount("gengar", "amoonguss"));
        assertTrue(loaded.movePredictionBonus("gengar", "shadowball")
            > loaded.movePredictionBonus("gengar", "sludgebomb"));
        assertEquals(0.5D, loaded.switchPredictionBonus("gengar", "amoonguss"));
        assertTrue(loaded.hasSpeciesData("gengar"));
    }

    @Test
    void disabledLearningHasNoEffectOnPrediction() {
        LearningStore store = new LearningStore(tempDir.resolve("disabled.json"));
        store.setEnabled(true);
        store.recordMove("gengar", "Shadow Ball");
        store.setEnabled(false);

        assertFalse(store.hasSpeciesData("gengar"));
        assertEquals(0.0D, store.movePredictionBonus("gengar", "shadowball"));
        assertEquals(0.0D, store.switchPredictionBonus("gengar", "amoonguss"));
    }
}
