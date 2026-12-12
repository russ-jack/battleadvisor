package com.jackkai.battleadvisor;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleStateTrackerTest {
    @Test
    void reflectAndLightScreenExpireIndependently() throws Exception {
        BattleStateTracker tracker = BattleStateTracker.INSTANCE;
        set(tracker, "conditions", BattleConditions.CLEAR.withScreens(true, true, false, false));
        set(tracker, "playerReflectExpiresAt", 6);
        set(tracker, "playerLightScreenExpiresAt", 8);
        set(tracker, "turnCounter", 6);

        expire(tracker);
        BattleConditions atSix = (BattleConditions) get(tracker, "conditions");
        assertFalse(atSix.reflectOnPlayer());
        assertTrue(atSix.lightScreenOnPlayer());

        set(tracker, "turnCounter", 8);
        expire(tracker);
        BattleConditions atEight = (BattleConditions) get(tracker, "conditions");
        assertFalse(atEight.reflectOnPlayer());
        assertFalse(atEight.lightScreenOnPlayer());
    }

    private static void expire(BattleStateTracker tracker) throws Exception {
        Method method = BattleStateTracker.class.getDeclaredMethod("expireFieldEffects");
        method.setAccessible(true);
        method.invoke(tracker);
    }

    private static void set(BattleStateTracker tracker, String name, Object value) throws Exception {
        Field field = BattleStateTracker.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(tracker, value);
    }

    private static Object get(BattleStateTracker tracker, String name) throws Exception {
        Field field = BattleStateTracker.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(tracker);
    }
}
