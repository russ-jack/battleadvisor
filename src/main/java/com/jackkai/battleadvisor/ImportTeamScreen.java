package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Screen for importing teams from Pokemon Showdown paste.
 */
public final class ImportTeamScreen extends Screen {
    private final Screen parent;
    private MultiLineEditBox pasteBox;
    private Button importButton;
    private Button cancelButton;
    private Button pasteClipboardButton;
    private String statusMessage = "";
    private int statusColor = 0xFF9AA4B8;

    public ImportTeamScreen(Screen parent) {
        super(Component.literal("Importar Equipo"));
        this.parent = parent;
    }

    public static void open(Minecraft client, Screen parent) {
        client.setScreen(new ImportTeamScreen(parent));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int boxWidth = Math.min(400, this.width - 40);
        int boxHeight = Math.min(200, this.height - 120);
        int boxX = centerX - boxWidth / 2;
        int boxY = 50;

        // Multi-line text box for paste
        pasteBox = new MultiLineEditBox(font, boxX, boxY, boxWidth, boxHeight,
            Component.literal("Pega tu equipo de Showdown aquí..."),
            Component.literal(""));
        pasteBox.setCharacterLimit(4000);
        addRenderableWidget(pasteBox);

        // Paste from clipboard button
        pasteClipboardButton = Button.builder(
            Component.literal("📋 Pegar del portapapeles"),
            btn -> pasteFromClipboard()
        ).bounds(boxX, boxY + boxHeight + 10, 150, 20).build();
        addRenderableWidget(pasteClipboardButton);

        // Import button
        importButton = Button.builder(
            Component.literal("✅ Importar"),
            btn -> importTeam()
        ).bounds(centerX - 105, boxY + boxHeight + 40, 100, 20).build();
        addRenderableWidget(importButton);

        // Cancel button
        cancelButton = Button.builder(
            Component.literal("❌ Cancelar"),
            btn -> onClose()
        ).bounds(centerX + 5, boxY + boxHeight + 40, 100, 20).build();
        addRenderableWidget(cancelButton);
    }

    private void pasteFromClipboard() {
        String clipboard = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (clipboard != null && !clipboard.isEmpty()) {
            pasteBox.setValue(clipboard);
            statusMessage = "📋 Texto pegado del portapapeles";
            statusColor = 0xFF4ADE80;
        } else {
            statusMessage = "⚠️ Portapapeles vacío";
            statusColor = 0xFFFBBF24;
        }
    }

    private void importTeam() {
        String paste = pasteBox.getValue();
        if (paste == null || paste.trim().isEmpty()) {
            statusMessage = "⚠️ Pega un equipo primero";
            statusColor = 0xFFFBBF24;
            return;
        }

        List<ShowdownImporter.ImportedSet> sets = ShowdownImporter.parse(paste);
        if (sets.isEmpty()) {
            statusMessage = "❌ No se pudo parsear el equipo";
            statusColor = 0xFFF87171;
            return;
        }

        // Success - show parsed info
        StringBuilder sb = new StringBuilder();
        sb.append("✅ Importados ").append(sets.size()).append(" Pokémon: ");
        for (int i = 0; i < Math.min(3, sets.size()); i++) {
            if (i > 0) sb.append(", ");
            sb.append(sets.get(i).species());
        }
        if (sets.size() > 3) sb.append("...");

        statusMessage = sb.toString();
        statusColor = 0xFF4ADE80;

        // Copy formatted team to clipboard
        StringBuilder export = new StringBuilder();
        for (var set : sets) {
            export.append(set.species());
            if (!set.item().isEmpty()) export.append(" @ ").append(set.item());
            export.append("\n");
            if (!set.ability().isEmpty()) export.append("Ability: ").append(set.ability()).append("\n");
            if (!set.nature().isEmpty()) export.append(set.nature()).append(" Nature\n");
            for (String move : set.moves()) {
                export.append("- ").append(move).append("\n");
            }
            export.append("\n");
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(export.toString().trim());

        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("✅ Equipo importado y copiado al portapapeles"), true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        int centerX = this.width / 2;

        // Title
        String title = "📥 IMPORTAR EQUIPO";
        font.drawInBatch(title, centerX - font.width(title) / 2, 15, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Subtitle
        String subtitle = "Pega un equipo en formato Pokemon Showdown";
        font.drawInBatch(subtitle, centerX - font.width(subtitle) / 2, 32, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Status message
        if (!statusMessage.isEmpty()) {
            font.drawInBatch(statusMessage, centerX - font.width(statusMessage) / 2,
                this.height - 30, statusColor, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }

        // Help text
        String help = "Ejemplo: Garchomp @ Life Orb / Ability: Rough Skin / Jolly Nature / - Earthquake";
        font.drawInBatch(UI.fit(font, help, this.width - 40), 20, this.height - 15, 0xFF6B7A94, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
