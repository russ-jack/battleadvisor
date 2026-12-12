package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Visual breeding advisor screen.
 * Shows ideal IVs, natures, EVs, egg moves, and alternatives.
 */
public final class BreedingScreen extends Screen {
    private final Screen parent;
    private EditBox searchBox;
    private Button searchButton;
    private Button formatButton;
    private Button archetypeButton;
    private Button closeButton;
    private Button copyButton;

    private String currentSpecies = "";
    private String currentFormat = "singles";
    private String currentArchetype = "standard";
    private BreedingAdvisor.BreedingRecommendation recommendation;
    private int scroll = 0;
    private List<String> availableArchetypes = new ArrayList<>();

    private static final int PANEL_W = 560;
    private static final int PANEL_H = 400;

    public BreedingScreen(Screen parent) {
        super(Component.literal("Asesor de Crianza"));
        this.parent = parent;
    }

    public static void open(Minecraft client, Screen parent) {
        client.setScreen(new BreedingScreen(parent));
    }

    public static void openFor(Minecraft client, Screen parent, String speciesId) {
        BreedingScreen screen = new BreedingScreen(parent);
        screen.currentSpecies = speciesId;
        client.setScreen(screen);
    }

    @Override
    protected void init() {
        int cx = (this.width - PANEL_W) / 2;
        int cy = (this.height - PANEL_H) / 2;

        // Search box
        searchBox = new EditBox(font, cx + 12, cy + 40, 200, 18, Component.literal(""));
        searchBox.setHint(Component.literal("Nombre del Pokémon..."));
        searchBox.setValue(currentSpecies);
        addRenderableWidget(searchBox);

        searchButton = Button.builder(
            Component.literal("🔍 Buscar"),
            btn -> searchPokemon()
        ).bounds(cx + 218, cy + 40, 70, 18).build();
        addRenderableWidget(searchButton);

        // Format toggle
        formatButton = Button.builder(
            Component.literal("Formato: " + (currentFormat.equals("singles") ? "Singles" : "VGC")),
            btn -> toggleFormat()
        ).bounds(cx + 296, cy + 40, 100, 18).build();
        addRenderableWidget(formatButton);

        // Archetype toggle
        archetypeButton = Button.builder(
            Component.literal("Tipo: " + currentArchetype),
            btn -> cycleArchetype()
        ).bounds(cx + 404, cy + 40, 140, 18).build();
        addRenderableWidget(archetypeButton);

        // Close button
        closeButton = Button.builder(
            Component.literal("❌ Cerrar"),
            btn -> onClose()
        ).bounds(cx + PANEL_W - 80, cy + PANEL_H - 28, 70, 18).build();
        addRenderableWidget(closeButton);

        // Copy button
        copyButton = Button.builder(
            Component.literal("📋 Copiar Set"),
            btn -> copySet()
        ).bounds(cx + 12, cy + PANEL_H - 28, 100, 18).build();
        addRenderableWidget(copyButton);

        // Auto-search if species provided
        if (!currentSpecies.isEmpty()) {
            searchPokemon();
        }
    }

    private void searchPokemon() {
        currentSpecies = searchBox.getValue().toLowerCase().trim().replace(' ', '_');
        if (currentSpecies.isEmpty()) return;

        // Update available archetypes
        availableArchetypes = BreedingAdvisor.getAvailableArchetypes(currentSpecies);
        if (!availableArchetypes.contains(currentArchetype)) {
            currentArchetype = availableArchetypes.get(0);
        }
        archetypeButton.setMessage(Component.literal("Tipo: " + currentArchetype));

        // Generate recommendation
        recommendation = BreedingAdvisor.recommend(currentSpecies, currentFormat, currentArchetype);
        scroll = 0;
    }

    private void toggleFormat() {
        currentFormat = currentFormat.equals("singles") ? "doubles" : "singles";
        formatButton.setMessage(Component.literal("Formato: " + (currentFormat.equals("singles") ? "Singles" : "VGC")));
        if (!currentSpecies.isEmpty()) {
            searchPokemon();
        }
    }

    private void cycleArchetype() {
        if (availableArchetypes.isEmpty()) return;
        int idx = availableArchetypes.indexOf(currentArchetype);
        currentArchetype = availableArchetypes.get((idx + 1) % availableArchetypes.size());
        archetypeButton.setMessage(Component.literal("Tipo: " + currentArchetype));
        if (!currentSpecies.isEmpty()) {
            searchPokemon();
        }
    }

    private void copySet() {
        if (recommendation == null) return;

        StringBuilder sb = new StringBuilder();
        sb.append(capitalize(recommendation.species()));
        if (!recommendation.idealItem().equals("Desconocida")) {
            sb.append(" @ ").append(recommendation.idealItem());
        }
        sb.append("\n");
        sb.append("Ability: ").append(recommendation.idealAbility()).append("\n");
        sb.append(recommendation.idealNature()).append(" Nature\n");

        // IVs
        sb.append("IVs: ");
        var ivs = recommendation.idealIvs();
        List<String> ivParts = new ArrayList<>();
        String[] keys = {"hp", "atk", "def", "spa", "spd", "spe"};
        String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
        for (int i = 0; i < keys.length; i++) {
            int val = ivs.getOrDefault(keys[i], 31);
            if (val < 31) {
                ivParts.add(val + " " + labels[i]);
            }
        }
        sb.append(ivParts.isEmpty() ? "31 All" : String.join(" / ", ivParts));
        sb.append("\n");

        // EVs
        var evs = recommendation.recommendedEvs();
        if (!evs.isEmpty()) {
            sb.append("EVs: ");
            List<String> evParts = new ArrayList<>();
            for (int i = 0; i < keys.length; i++) {
                int val = evs.getOrDefault(keys[i], 0);
                if (val > 0) evParts.add(val + " " + labels[i]);
            }
            sb.append(String.join(" / ", evParts));
            sb.append("\n");
        }

        // Moves
        for (String move : recommendation.idealMoves()) {
            sb.append("- ").append(move).append("\n");
        }

        Minecraft.getInstance().keyboardHandler.setClipboard(sb.toString().trim());
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("✅ Set copiado al portapapeles"), true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        int cx = (this.width - PANEL_W) / 2;
        int cy = (this.height - PANEL_H) / 2;

        // Panel background
        graphics.fill(cx, cy, cx + PANEL_W, cy + PANEL_H, 0xF2111116);
        graphics.fill(cx, cy, cx + PANEL_W, cy + 2, 0xFFF0B4A4);
        graphics.fill(cx, cy, cx + PANEL_W, cy + 1, 0xFFFEAEBB);
        graphics.fill(cx, cy + PANEL_H - 1, cx + PANEL_W, cy + PANEL_H, 0xFFFEAEBB);

        // Title
        String title = "🥚 ASESOR DE CRIANZA";
        font.drawInBatch(title, cx + PANEL_W / 2 - font.width(title) / 2, cy + 12, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        if (recommendation != null) {
            renderRecommendation(graphics, cx + 12, cy + 70, PANEL_W - 24);
        } else {
            // Empty state
            String msg = "Busca un Pokémon para ver recomendaciones de crianza";
            font.drawInBatch(msg, cx + PANEL_W / 2 - font.width(msg) / 2, cy + 150, 0xFF9AA4B8, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            String hint = "Ejemplos: garchomp, incineroar, amoonguss, porygon2";
            font.drawInBatch(hint, cx + PANEL_W / 2 - font.width(hint) / 2, cy + 170, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void renderRecommendation(GuiGraphics graphics, int x, int y, int w) {
        var rec = recommendation;
        int cy = y - scroll;

        graphics.enableScissor(x, y - 5, x + w, y + 290);

        // ===== RESUMEN EJECUTIVO (QUÉ CRIAR Y POR QUÉ) =====
        graphics.fill(x, cy, x + w, cy + 75, 0xFF1A2A1A);
        graphics.fill(x, cy, x + w, cy + 1, 0xFF4ADE80);

        // Sprite + Name + Set name
        drawPokemonSprite(graphics, rec.species(), x + 8, cy + 8, 48);
        font.drawInBatch(capitalize(rec.species()), x + 64, cy + 12, 0xFFFFFFFF, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        font.drawInBatch(rec.targetSet(), x + 64, cy + 26, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        font.drawInBatch("Formato: " + (currentFormat.equals("singles") ? "Singles" : "VGC"),
            x + 64, cy + 40, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // POR QUÉ CRIAR ESTE POKÉMON (explicación clara)
        String whyBreed = getWhyBreedExplanation(rec);
        font.drawInBatch("💡 " + UI.fit(font, whyBreed, w - 80), x + 64, cy + 56, 0xFF4ADE80, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 85;

        // ===== PASOS PARA CRIARLO (GUÍA RÁPIDA) =====
        graphics.fill(x, cy, x + w, cy + 1, 0x33FFFFFF);
        cy += 8;
        font.drawInBatch("📋 PASOS PARA CRIARLO:", x, cy, 0xFF60A5FA, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;

        List<String> steps = getBreedingSteps(rec);
        for (int i = 0; i < steps.size(); i++) {
            font.drawInBatch((i + 1) + ". " + UI.fit(font, steps.get(i), w - 20), x + 4, cy, 0xFFF5F5F7, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 12;
        }
        cy += 10;

        // ===== NATURE =====
        cy = drawSection(graphics, x, cy, w, "🌿 NATURALEZA");
        font.drawInBatch("Ideal: " + rec.idealNature(), x + 8, cy, 0xFF4ADE80, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 12;
        String alts = "Alternativas: " + String.join(", ", rec.alternativeNatures());
        font.drawInBatch(UI.fit(font, alts, w - 16), x + 8, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        // ===== IVs =====
        cy = drawSection(graphics, x, cy, w, "📊 IVs IDEALES");
        drawIvsVisual(graphics, x + 8, cy, w - 16, rec.idealIvs());
        cy += 30;
        font.drawInBatch(UI.fit(font, rec.ivNotes(), w - 16), x + 8, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        // ===== EVs =====
        cy = drawSection(graphics, x, cy, w, "💪 EVs RECOMENDADOS");
        drawEvsVisual(graphics, x + 8, cy, w - 16, rec.recommendedEvs());
        cy += 30;
        font.drawInBatch(UI.fit(font, rec.evNotes(), w - 16), x + 8, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        // ===== ABILITY + ITEM =====
        cy = drawSection(graphics, x, cy, w, "⚡ HABILIDAD Y OBJETO");
        font.drawInBatch(rec.idealAbility() + " @ " + rec.idealItem(), x + 8, cy, 0xFF60A5FA, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 12;
        font.drawInBatch(UI.fit(font, rec.abilityNotes(), w - 16), x + 8, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        // ===== MOVES =====
        cy = drawSection(graphics, x, cy, w, "🎯 MOVIMIENTOS");
        for (String move : rec.idealMoves()) {
            boolean isEgg = rec.eggMovesNeeded().contains(move);
            String prefix = isEgg ? "🥚 " : "• ";
            int color = isEgg ? 0xFFFBBF24 : 0xFFF5F5F7;
            font.drawInBatch(prefix + move, x + 8, cy, color, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            // Show alternatives
            var moveAlts = rec.moveAlternatives().get(move);
            if (moveAlts != null && !moveAlts.isEmpty()) {
                font.drawInBatch("  Alt: " + String.join(", ", moveAlts), x + 24, cy + 10, 0xFF6B7A94, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
                cy += 10;
            }
            cy += 12;
        }
        cy += 8;

        // ===== EGG MOVES =====
        if (!rec.eggMovesNeeded().isEmpty()) {
            cy = drawSection(graphics, x, cy, w, "🥚 MOVIMIENTOS HUEVO");
            for (String move : rec.eggMovesNeeded()) {
                font.drawInBatch("• " + move, x + 8, cy, 0xFFFBBF24, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
                cy += 12;

                var fathers = rec.eggMoveFathers().get(move);
                if (fathers != null && !fathers.isEmpty()) {
                    String fathersText = "  Padres: " + String.join(", ", fathers.stream().limit(3).collect(Collectors.toList()));
                    font.drawInBatch(UI.fit(font, fathersText, w - 30), x + 16, cy, 0xFF9AA4B8, false,
                        graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
                    cy += 12;
                }
            }
            cy += 8;
        }

        // ===== WARNINGS =====
        if (!rec.warnings().isEmpty()) {
            cy = drawSection(graphics, x, cy, w, "⚠️ ADVERTENCIAS");
            for (String warning : rec.warnings()) {
                font.drawInBatch(UI.fit(font, warning, w - 16), x + 8, cy, 0xFFFBBF24, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
                cy += 12;
            }
            cy += 8;
        }

        // ===== STRATEGY =====
        cy = drawSection(graphics, x, cy, w, "📖 ESTRATEGIA");
        font.drawInBatch(UI.fit(font, rec.strategy(), w - 16), x + 8, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        graphics.disableScissor();

        // Store content height for scroll bounds
        contentHeight = cy - y + scroll;

        // Scroll indicator
        int contentH = contentHeight;
        if (contentH > 290) {
            int scrollbarH = Math.max(20, 290 * 290 / contentH);
            int scrollbarY = y + (int) ((double) scroll / contentH * 290);
            graphics.fill(x + w - 4, y, x + w - 1, y + 290, 0x20FFFFFF);
            graphics.fill(x + w - 4, scrollbarY, x + w - 1, scrollbarY + scrollbarH, 0x80F0B4A4);
        }
    }

    private int drawSection(GuiGraphics graphics, int x, int y, int w, String title) {
        graphics.fill(x, y, x + w, y + 1, 0x33FFFFFF);
        font.drawInBatch(title, x, y + 5, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        return y + 20;
    }

    private void drawIvsVisual(GuiGraphics graphics, int x, int y, int w, Map<String, Integer> ivs) {
        String[] keys = {"hp", "atk", "def", "spa", "spd", "spe"};
        String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
        int barW = (w - 60) / 6;

        for (int i = 0; i < 6; i++) {
            int val = ivs.getOrDefault(keys[i], 31);
            int bx = x + i * (barW + 4);
            int color = val == 31 ? 0xFF4ADE80 : val == 0 ? 0xFFF87171 : 0xFFFBBF24;

            // Bar
            graphics.fill(bx, y, bx + barW, y + 16, 0xFF0D0E14);
            int fillW = (int) (barW * val / 31.0);
            graphics.fill(bx, y, bx + fillW, y + 16, color);

            // Label + value
            font.drawInBatch(labels[i], bx, y + 18, 0xFF9AA4B8, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            font.drawInBatch(String.valueOf(val), bx + barW / 2 - 3, y + 4, 0xFFFFFFFF, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }
    }

    private void drawEvsVisual(GuiGraphics graphics, int x, int y, int w, Map<String, Integer> evs) {
        String[] keys = {"hp", "atk", "def", "spa", "spd", "spe"};
        String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
        int barW = (w - 60) / 6;

        for (int i = 0; i < 6; i++) {
            int val = evs.getOrDefault(keys[i], 0);
            int bx = x + i * (barW + 4);
            int color = val >= 252 ? 0xFF60A5FA : val > 0 ? 0xFF9AA4B8 : 0xFF333333;

            // Bar
            graphics.fill(bx, y, bx + barW, y + 16, 0xFF0D0E14);
            int fillW = (int) (barW * val / 252.0);
            if (fillW > 0) {
                graphics.fill(bx, y, bx + fillW, y + 16, color);
            }

            // Label + value
            font.drawInBatch(labels[i], bx, y + 18, 0xFF9AA4B8, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            if (val > 0) {
                font.drawInBatch(String.valueOf(val), bx + 2, y + 4, 0xFFFFFFFF, false,
                    graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            }
        }
    }

    private void drawPokemonSprite(GuiGraphics graphics, String species, int x, int y, int size) {
        graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF0D0E14);
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0x30FFFFFF);

        ResourceLocation sprite = PokemonSpriteCache.get(species);
        if (sprite != null) {
            RenderSystem.setShaderTexture(0, sprite);
            RenderSystem.enableBlend();
            graphics.blit(sprite, x, y, 0, 0, size, size, size, size);
            RenderSystem.disableBlend();
        } else {
            String initial = species.substring(0, 1).toUpperCase();
            font.drawInBatch(initial, x + size / 2 - 3, y + size / 2 - 4, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }
    }

    private int contentHeight = 0;

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (recommendation != null && vertical != 0) {
            int maxScroll = Math.max(0, contentHeight - 280);
            scroll = Math.max(0, Math.min(scroll - (int) (vertical * 20), maxScroll));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).replace('_', ' ');
    }

    /**
     * Explica POR QUÉ criar este Pokémon en lenguaje simple.
     */
    private String getWhyBreedExplanation(BreedingAdvisor.BreedingRecommendation rec) {
        String species = rec.species().toLowerCase();
        String set = rec.targetSet().toLowerCase();

        // Explicaciones específicas por Pokémon y set
        if (set.contains("trick room") || set.contains("tr")) {
            return "Para equipos Trick Room: muy lento pero pega fuerte cuando TR está activo";
        }
        if (set.contains("support") || set.contains("redirector")) {
            return "Para apoyar al equipo: distrae al rival y protege a tus atacantes";
        }
        if (set.contains("sweeper") || set.contains("attacker")) {
            return "Para hacer sweep: muy rápido y fuerte, puede ganar solo si tiene oportunidad";
        }
        if (set.contains("wall")) {
            return "Para tanquear: aguanta mucho daño y desgasta al rival";
        }
        if (set.contains("rain")) {
            return "Para equipos de lluvia: velocidad x2 bajo lluvia y ataques Water potenciados";
        }
        if (set.contains("sun")) {
            return "Para equipos de sol: velocidad x2 bajo sol y ataques Fire potenciados";
        }
        if (set.contains("sand")) {
            return "Para equipos de arena: velocidad x2 bajo arena y ataques Rock potenciados";
        }
        if (set.contains("snow")) {
            return "Para equipos de nieve: velocidad x2 bajo nieve y ataques Ice potenciados";
        }

        // Explicación genérica basada en el rol
        if (rec.idealAbility().toLowerCase().contains("intimidate")) {
            return "Para debilitar al rival: baja el ataque de los enemigos al entrar al campo";
        }
        if (rec.idealAbility().toLowerCase().contains("prankster")) {
            return "Para speed control: usa movimientos de estado con prioridad +1";
        }
        if (rec.idealAbility().toLowerCase().contains("regenerator")) {
            return "Para sustain: se cura 1/3 de HP cada vez que cambia";
        }

        return "Para tu equipo competitivo: tiene un rol específico que complementa a tus otros Pokémon";
    }

    /**
     * Genera pasos concretos para criar el Pokémon.
     */
    private List<String> getBreedingSteps(BreedingAdvisor.BreedingRecommendation rec) {
        List<String> steps = new ArrayList<>();

        // Paso 1: Conseguir el Pokémon base
        steps.add("Consigue un " + capitalize(rec.species()) + " (captura o intercambio)");

        // Paso 2: Naturaleza
        if (rec.idealIvs().getOrDefault("spe", 31) == 0) {
            steps.add("Naturaleza: " + rec.idealNature() + " (baja velocidad para Trick Room)");
        } else if (rec.idealIvs().getOrDefault("atk", 31) == 0) {
            steps.add("Naturaleza: " + rec.idealNature() + " (baja ataque físico para Foul Play)");
        } else {
            steps.add("Naturaleza: " + rec.idealNature() + " (para maximizar su rol)");
        }

        // Paso 3: IVs especiales
        List<String> specialIvs = new ArrayList<>();
        if (rec.idealIvs().getOrDefault("spe", 31) == 0) {
            specialIvs.add("0 Spe");
        }
        if (rec.idealIvs().getOrDefault("atk", 31) == 0) {
            specialIvs.add("0 Atk");
        }
        if (!specialIvs.isEmpty()) {
            steps.add("IVs especiales: " + String.join(" y ", specialIvs) + " (usa Destiny Knot con esos IVs)");
        } else {
            steps.add("IVs: 31 en todo lo posible (usa Destiny Knot con 5-6 IVs)");
        }

        // Paso 4: Habilidad oculta si es necesaria
        if (rec.warnings().stream().anyMatch(w -> w.contains("OCULTA") || w.contains("hidden"))) {
            steps.add("Habilidad OCULTA: necesitas Ability Patch o criar con un padre que la tenga");
        }

        // Paso 5: Egg moves si los hay
        if (!rec.eggMovesNeeded().isEmpty()) {
            String firstEggMove = rec.eggMovesNeeded().get(0);
            List<String> fathers = rec.eggMoveFathers().get(firstEggMove);
            if (fathers != null && !fathers.isEmpty()) {
                steps.add("Movimiento huevo: " + firstEggMove + " (padre: " + fathers.get(0) + ")");
            } else {
                steps.add("Movimiento huevo: " + firstEggMove + " (busca un padre que lo tenga)");
            }
        }

        // Paso 6: EVs
        String evSummary = rec.recommendedEvs().entrySet().stream()
            .filter(e -> e.getValue() > 0)
            .map(e -> e.getValue() + " " + e.getKey().toUpperCase())
            .reduce((a, b) -> a + " / " + b)
            .orElse("252 Atk / 252 Spe");
        steps.add("EVs: " + evSummary + " (entrena o usa vitaminas)");

        // Paso 7: Movimientos finales
        if (!rec.idealMoves().isEmpty()) {
            steps.add("Movimientos: " + String.join(", ", rec.idealMoves().subList(0, Math.min(2, rec.idealMoves().size()))) + "...");
        }

        return steps;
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
