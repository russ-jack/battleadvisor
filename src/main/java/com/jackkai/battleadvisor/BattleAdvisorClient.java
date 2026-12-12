package com.jackkai.battleadvisor;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Client entrypoint for Battle Advisor.
 * Simplified to 4 essential keybinds: H, G, P, K
 */
public final class BattleAdvisorClient implements ClientModInitializer {
    public static final String MOD_ID = "battleadvisor";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    // 6 essential keybinds
    private static KeyMapping toggleHudKey;           // H - Toggle HUD
    private static KeyMapping cycleTargetKey;         // G - Cycle opponent target (doubles)
    private static KeyMapping openTeamLabKey;         // P - Open Team Lab (full analysis)
    private static KeyMapping toggleSwitchAdvisorKey; // K - Toggle Switch Advisor panel
    private static KeyMapping openTeamOptimizerKey;   // O - Open Team Optimizer Pro
    private static KeyMapping openBreedingKey;        // B - Open Breeding Advisor

    // Removed keybinds (now configurable via config file):
    // - Scale up/down: Use mouse wheel while hovering panel
    // - Reset Layout: Delete config file or use /battleadvisor reset command
    // - Beginner Mode: Toggle in config
    // - Learning Mode: Toggle in config
    // - Open Battle Team: Redundant with Team Lab (P)

    @Override
    public void onInitializeClient() {
        // Register keybindings
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.toggle",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            "category.battleadvisor"
        ));
        cycleTargetKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.target",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_G,
            "category.battleadvisor"
        ));
        openTeamLabKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.teamlab",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            "category.battleadvisor"
        ));
        toggleSwitchAdvisorKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.toggleswitch",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "category.battleadvisor"
        ));
        openTeamOptimizerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.optimizer",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            "category.battleadvisor"
        ));
        openBreedingKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "key.battleadvisor.breeding",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "category.battleadvisor"
        ));


        // Load data and config
        PokemonCompetitiveData.load();
        BattleAdvisorConfig.load();
        LearningStore.getInstance().setEnabled(BattleAdvisorConfig.get().learningEnabled);
        BattleStateTracker.INSTANCE.setHudEnabled(BattleAdvisorConfig.get().hudEnabled);
        SwitchAdvisorHud.setEnabled(BattleAdvisorConfig.get().switchAdvisorEnabled);

        // Register trackers and renderers
        BattleStateTracker.INSTANCE.register();
        BattleAdvisorHud.register();

        // Keybind handling loop
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.consumeClick()) {
                BattleAdvisorClient.toggleHud(client);
            }
            while (cycleTargetKey.consumeClick()) {
                BattleStateTracker.INSTANCE.cycleOpponentTarget();
            }
            while (openTeamLabKey.consumeClick()) {
                TeamAdvisorScreen.open(client);
            }
            while (toggleSwitchAdvisorKey.consumeClick()) {
                BattleAdvisorClient.toggleSwitchAdvisor(client);
            }
            while (openTeamOptimizerKey.consumeClick()) {
                TeamOptimizerScreen.open(client);
            }
            while (openBreedingKey.consumeClick()) {
                BreedingScreen.open(client, null);
            }

        });

        LOGGER.info("Battle Advisor initialized. Keybinds: H=HUD, G=Target, P=Team Lab, K=Switch, O=Optimizer, B=Breeding");
    }

    public static void toggleHud(net.minecraft.client.Minecraft client) {
        BattleStateTracker.INSTANCE.toggleHud();
        boolean enabled = BattleStateTracker.INSTANCE.isHudEnabled();
        BattleAdvisorConfig.get().hudEnabled = enabled;
        BattleAdvisorConfig.save();
        if (client.player != null) {
            client.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal(
                    enabled ? "Battle Advisor: activado" : "Battle Advisor: desactivado"
                ),
                true
            );
        }
    }

    public static void toggleSwitchAdvisor(net.minecraft.client.Minecraft client) {
        SwitchAdvisorHud.toggle();
        boolean enabled = SwitchAdvisorHud.isEnabled();
        BattleAdvisorConfig.get().switchAdvisorEnabled = enabled;
        BattleAdvisorConfig.save();
        if (client.player != null) {
            client.player.displayClientMessage(
                net.minecraft.network.chat.Component.literal(
                    enabled ? "Battle Advisor: panel de cambios activado" : "Battle Advisor: panel de cambios desactivado"
                ),
                true
            );
        }
    }

    // Keybind check methods (used by HUD input handlers)
    public static boolean isToggleKey(int keyCode, int scanCode) {
        return toggleHudKey != null && toggleHudKey.matches(keyCode, scanCode);
    }

    public static boolean isTargetKey(int keyCode, int scanCode) {
        return cycleTargetKey != null && cycleTargetKey.matches(keyCode, scanCode);
    }

    public static boolean isTeamKey(int keyCode, int scanCode) {
        return openTeamLabKey != null && openTeamLabKey.matches(keyCode, scanCode);
    }

    public static boolean isToggleSwitchAdvisorKey(int keyCode, int scanCode) {
        return toggleSwitchAdvisorKey != null && toggleSwitchAdvisorKey.matches(keyCode, scanCode);
    }

    public static boolean isTeamOptimizerKey(int keyCode, int scanCode) {
        return openTeamOptimizerKey != null && openTeamOptimizerKey.matches(keyCode, scanCode);
    }

    public static boolean isBreedingKey(int keyCode, int scanCode) {
        return openBreedingKey != null && openBreedingKey.matches(keyCode, scanCode);
    }

// Scale up/down now handled by mouse wheel on panel (see BattleAdvisorHud)
// Beginner mode, learning mode, reset layout - configurable via config file
}