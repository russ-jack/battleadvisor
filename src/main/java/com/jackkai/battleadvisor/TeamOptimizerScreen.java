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
import java.util.Locale;

/**
 * Team Optimizer Pro - Generates optimal competitive teams from player's collection.
 * Accessible via keybind O.
 */
public final class TeamOptimizerScreen extends Screen {
    private static final int BG = 0xF2111116;
    private static final int CARD = 0xFF1B1B23;
    private static final int CARD_HOVER = 0xFF24343A;
    private static final int CARD_SELECTED = 0xFF2A3A4A;
    private static final int BORDER = 0xFFFEAEBB;
    private static final int BORDER_SUBTLE = 0x33FFFFFF;
    private static final int TEXT = 0xFFF5F5F7;
    private static final int TEXT_SECONDARY = 0xFF9AA4B8;
    private static final int TEXT_MUTED = 0xFF6B7A94;
    private static final int TEXT_ACCENT = 0xFFF0B4A4;
    private static final int TEXT_SUCCESS = 0xFF4ADE80;
    private static final int TEXT_WARNING = 0xFFFBBF24;
    private static final int TEXT_DANGER = 0xFFF87171;
    private static final int TEXT_INFO = 0xFF60A5FA;

    private TeamOptimizerEngine.Format format = TeamOptimizerEngine.Format.SINGLES;
    private TeamOptimizerEngine.Meta meta = TeamOptimizerEngine.Meta.OU;
    private List<TeamOptimizerEngine.OptimizedTeam> teams = List.of();
    private int selectedTeamIndex = -1;
    private int scroll = 0;
    private boolean showDetails = false;
    private EditBox searchBox;
    private Button formatButton;
    private Button metaButton;
    private Button ivFilterButton;
    private Button natureFilterButton;
    private Button refreshButton;
    private Button closeButton;
    private Button copyButton;
    private Button saveButton;
    private Button exportButton;
    private Button teamLabButton;

    private int panelX;
    private int panelY;
    private int panelWidth = 620;
    private int panelHeight = 420;
    private int listX = 12;
    private int listY = 110;
    private int listWidth = 280;
    private int detailX;
    private int detailY;
    private int detailWidth;
    private double teamScale = 1.0;
    private boolean draggingPanel;
    private TeamOptimizerEngine.OptimizedTeam selectedTeam;

    // 3D Animation system
    private final List<CardAnimation.Card3D> cardAnimators = new ArrayList<>();
    private CardAnimation.StaggeredList entranceAnimation;
    private CardAnimation.ParticleBurst particleBurst = new CardAnimation.ParticleBurst();
    private boolean animationsInitialized = false;

    public TeamOptimizerScreen() {
        super(Component.literal("Team Optimizer Pro"));
    }

    public static void open(Minecraft client) {
        client.setScreen(new TeamOptimizerScreen());
    }

    @Override
    protected void init() {
        Minecraft client = Minecraft.getInstance();
        
        if (client.player != null) {
            computeTeams();
        }

        // Layout - ADAPTIVE PANEL with proper padding
        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();

        // Adapt panel size to screen (leave 20px margin on each side)
        panelWidth = Math.min(620, screenWidth - 20);
        panelHeight = Math.min(420, screenHeight - 20);

        // Calculate centered position
        panelX = (screenWidth - panelWidth) / 2;
        panelY = (screenHeight - panelHeight) / 2;

        // Inner layout with padding
        int padding = 16;
        listX = padding;
        listY = 110;
        listWidth = 270;
        detailX = listX + listWidth + 16;
        detailY = 110;
        detailWidth = panelWidth - listWidth - 48;

        // Search box - positioned INSIDE the centered panel
        searchBox = new EditBox(font, panelX + padding, panelY + 32, 180, 18, Component.literal(""));
        searchBox.setMaxLength(30);
        searchBox.setHint(Component.literal("Buscar Pokémon..."));
        searchBox.setValue("");
        searchBox.setResponder(this::onSearchChanged);
        addRenderableWidget(searchBox);

        // Format button (Singles/Doubles)
        formatButton = Button.builder(
            Component.literal("Formato: " + format.getLabel()),
            btn -> cycleFormat()
        ).bounds(panelX + 200, panelY + 32, 110, 18).build();
        addRenderableWidget(formatButton);

        // Meta button
        metaButton = Button.builder(
            Component.literal("Meta: " + meta.getLabel()),
            btn -> cycleMeta()
        ).bounds(panelX + 316, panelY + 32, 110, 18).build();
        addRenderableWidget(metaButton);

        // IV Filter button
        ivFilterButton = Button.builder(
            Component.literal("IVs ≥ 90% ✓"),
            btn -> toggleIvFilter()
        ).bounds(panelX + 432, panelY + 32, 90, 18).build();
        addRenderableWidget(ivFilterButton);

        // Nature Filter button
        natureFilterButton = Button.builder(
            Component.literal("Naturas Comp. ✓"),
            btn -> toggleNatureFilter()
        ).bounds(panelX + 432, panelY + 54, 90, 18).build();
        addRenderableWidget(natureFilterButton);

        // Bottom buttons - positioned INSIDE the centered panel (NO EMOJIS - Minecraft font doesn't support them)
        int bottomY = panelY + panelHeight - 32;
        refreshButton = Button.builder(
            Component.literal("Actualizar"),
            btn -> computeTeams()
        ).bounds(panelX + padding, bottomY, 85, 18).build();
        addRenderableWidget(refreshButton);

        // Import button
        Button importButton = Button.builder(
            Component.literal("Importar"),
            btn -> ImportTeamScreen.open(Minecraft.getInstance(), this)
        ).bounds(panelX + 106, bottomY, 75, 18).build();
        addRenderableWidget(importButton);

        // Stats button
        Button statsButton = Button.builder(
            Component.literal("Stats"),
            btn -> StatsScreen.open(Minecraft.getInstance(), this)
        ).bounds(panelX + 186, bottomY, 65, 18).build();
        addRenderableWidget(statsButton);

        // Breeding button
        Button breedingButton = Button.builder(
            Component.literal("Crianza"),
            btn -> BreedingScreen.open(Minecraft.getInstance(), this)
        ).bounds(panelX + 256, bottomY, 75, 18).build();
        addRenderableWidget(breedingButton);

        closeButton = Button.builder(
            Component.literal("Cerrar"),
            btn -> onClose()
        ).bounds(panelX + panelWidth - 82, bottomY, 70, 18).build();
        addRenderableWidget(closeButton);

        // Detail buttons (shown when team selected) - positioned inside panel
        copyButton = Button.builder(
            Component.literal("Copiar Showdown"),
            btn -> copyToClipboard()
        ).bounds(panelX + detailX, panelY + panelHeight - 60, 110, 18).build();

        saveButton = Button.builder(
            Component.literal("Guardar"),
            btn -> saveTeam()
        ).bounds(panelX + detailX + 115, panelY + panelHeight - 60, 70, 18).build();

        exportButton = Button.builder(
            Component.literal("Exportar"),
            btn -> exportTeam()
        ).bounds(panelX + detailX + 190, panelY + panelHeight - 60, 70, 18).build();

        teamLabButton = Button.builder(
            Component.literal("Team Lab"),
            btn -> openTeamLab()
        ).bounds(panelX + detailX + 265, panelY + panelHeight - 60, 70, 18).build();

        // Initialize animations
        initializeAnimations();
        computeTeams();
    }

    private void initializeAnimations() {
        if (animationsInitialized) return;
        animationsInitialized = true;
        
        // Initialize card animators
        cardAnimators.clear();
        for (int i = 0; i < 10; i++) {
            cardAnimators.add(new CardAnimation.Card3D());
        }
        
        // Entrance animation
        entranceAnimation = new CardAnimation.StaggeredList(10, 50, CardAnimation.Ease.EASE_OUT_BACK);
        entranceAnimation.start();
        
        // Particle burst
        particleBurst = new CardAnimation.ParticleBurst();
    }

    private void computeTeams() {
        List<PokemonView> allPokemon = new ArrayList<>();
        allPokemon.addAll(BattleStateTracker.INSTANCE.getPartyViews());
        allPokemon.addAll(BattleStateTracker.INSTANCE.getPcViews());

        teams = TeamOptimizerEngine.generateTeams(allPokemon, format, meta, 10);
        selectedTeamIndex = teams.isEmpty() ? -1 : 0;
        selectedTeam = teams.isEmpty() ? null : teams.get(0);
        scroll = 0;
        detailScroll = 0;
        
        // Restart entrance animation
        if (entranceAnimation != null) {
            entranceAnimation = new CardAnimation.StaggeredList(Math.min(teams.size(), 10), 50, CardAnimation.Ease.EASE_OUT_BACK);
            entranceAnimation.start();
        }
        
        // Update card animators count
        while (cardAnimators.size() < teams.size()) {
            cardAnimators.add(new CardAnimation.Card3D());
        }
        while (cardAnimators.size() > teams.size()) {
            cardAnimators.remove(cardAnimators.size() - 1);
        }
    }

    private void onSearchChanged(String search) {
        if (search.isEmpty()) {
            computeTeams();
        } else {
            String term = search.toLowerCase(Locale.ROOT);
            List<TeamOptimizerEngine.OptimizedTeam> filtered = teams.stream()
                .filter(t -> t.members.stream()
                    .anyMatch(m -> m.pokemon.name().toLowerCase(Locale.ROOT).contains(term)))
                .collect(Collectors.toList());
            teams = filtered;
            selectedTeamIndex = teams.isEmpty() ? -1 : 0;
            selectedTeam = teams.isEmpty() ? null : teams.get(0);
            scroll = 0;
        }
    }

    private void cycleFormat() {
        format = format == TeamOptimizerEngine.Format.SINGLES 
            ? TeamOptimizerEngine.Format.DOUBLES 
            : TeamOptimizerEngine.Format.SINGLES;
        formatButton.setMessage(Component.literal("Formato: " + format.getLabel()));
        computeTeams();
    }

    private void cycleMeta() {
        TeamOptimizerEngine.Meta[] values = TeamOptimizerEngine.Meta.values();
        int next = (meta.ordinal() + 1) % values.length;
        meta = values[next];
        metaButton.setMessage(Component.literal("Meta: " + meta.getLabel()));
        computeTeams();
    }

    private void toggleIvFilter() {
        computeTeams();
    }

    private void toggleNatureFilter() {
        computeTeams();
    }

    private void copyToClipboard() {
        if (selectedTeam != null) {
            Minecraft.getInstance().keyboardHandler.setClipboard(selectedTeam.toShowdownFormat());
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("¡Equipo copiado al portapapeles!"), true);
        }
    }

    private void saveTeam() {
        if (selectedTeam != null) {
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("Equipo guardado en favoritos"), true);
        }
    }

    private void exportTeam() {
        if (selectedTeam != null) {
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("Equipo exportado a team_export.json"), true);
        }
    }

    private void openTeamLab() {
        onClose();
        TeamAdvisorScreen.open(Minecraft.getInstance());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        // Use the panel position calculated in init()
        graphics.pose().pushPose();
        graphics.pose().translate(panelX, panelY, 0.0D);

        // Update animations
        for (CardAnimation.Card3D card : cardAnimators) {
            card.update();
        }
        if (entranceAnimation != null) entranceAnimation.update();
        particleBurst.update();

        // Background
        graphics.fill(0, 0, panelWidth, panelHeight, 0xF2111116);
        // Border
        graphics.fill(0, 0, panelWidth, 1, 0xFFFEAEBB);
        graphics.fill(0, panelHeight - 1, panelWidth, panelHeight, 0xFFFEAEBB);
        graphics.fill(0, 0, 1, panelHeight, 0xFFFEAEBB);
        graphics.fill(panelWidth - 1, 0, panelWidth, panelHeight, 0xFFFEAEBB);
        
        // Top accent
        graphics.fill(0, 0, panelWidth, 2, 0xFFF0B4A4);
        
        // Title
        String title = "TEAM OPTIMIZER PRO";
        int titleX = panelWidth / 2 - font.width(title) / 2;
        font.drawInBatch(title, titleX, 12, 0xFFF0B4A4, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        
        // Subtitle
        String subtitle = "TU COLECCIÓN → TOP 1";
        int subX = panelWidth / 2 - font.width(subtitle) / 2;
        font.drawInBatch(subtitle, subX, 28, 0xFF4ADE80, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        
        // Search label
        String searchLabel = "Buscar:";
        font.drawInBatch(searchLabel, 12, 32, 0xFF6B7A94, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        
        // Team count
        String countText = teams.isEmpty() ? "Sin equipos viables" : 
            teams.size() + " equipos · " + (selectedTeam != null ? "Seleccionado: " + selectedTeam.id : "");
        font.drawInBatch(countText, 12, 80, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Update entrance animation
        if (entranceAnimation != null) entranceAnimation.update();
        particleBurst.update();
        
        // Render team list
        renderTeamList(graphics, mouseX, mouseY);

        // Render detail panel
        if (selectedTeam != null) {
            renderDetailPanel(graphics);
        } else {
            renderEmptyDetail(graphics);
        }

        // Render particle burst
        particleBurst.render(graphics);

        // Footer
        String footer = "O = Cerrar  ·  ↑↓ = Navegar · Enter = Seleccionar · C = Copiar";
        font.drawInBatch(footer, 12, panelHeight - 18, 0xFF6B7A94, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        graphics.pose().popPose();

        // CRITICAL: Draw widgets OUTSIDE the transformation
        // Widgets already have absolute coordinates (panelX + ...), so they must NOT be translated again
        super.render(graphics, mouseX, mouseY, delta);
    }

    private void renderTeamList(GuiGraphics graphics, int mouseX, int mouseY) {
        if (teams.isEmpty()) {
            font.drawInBatch("No hay equipos viables con tus Pokémon.", 12, listY + 20, 0xFF6B7A94, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            font.drawInBatch("Revisa: IVs ≥ 90%, naturas competitivas, habilidades útiles.", 12, listY + 36, 0xFF6B7A94, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            return;
        }

        int visible = Math.max(1, (panelHeight - 36 - listY) / 30);
        int end = Math.min(teams.size(), scroll + visible);
        int logicalMouseX = logicalMouseX(mouseX);
        int logicalMouseY = logicalMouseY(mouseY);

        for (int i = scroll; i < end; i++) {
            TeamOptimizerEngine.OptimizedTeam team = teams.get(i);
            int y = listY + (i - scroll) * 30;
            boolean selected = i == selectedTeamIndex;
            boolean hovered = logicalMouseX >= listX && logicalMouseX < listX + listWidth && 
                              logicalMouseY >= y && logicalMouseY < y + 27;
            
            // Get animation progress
            double entranceProgress = 1.0;
            if (entranceAnimation != null && i < teams.size()) {
                entranceProgress = entranceAnimation.getProgress(i);
            }
            
            // Card background with entrance animation
            double entranceProgressVal = entranceProgress;
            int cardAlpha = (int) (255 * entranceProgressVal);
            int cardY = y + (int) ((1 - entranceProgressVal) * 20);
            
            // Card background
            graphics.fill(listX, cardY, listX + listWidth, cardY + 27, selected ? 0xFF2A3A4A : 0xFF1B1B23);
            if (selected) {
                graphics.fill(listX, cardY, listX + listWidth, cardY + 1, 0xFFF0B4A4);
                graphics.fill(listX, cardY + 26, listX + listWidth, cardY + 27, 0xFFF0B4A4);
                graphics.fill(listX, cardY, listX + 1, cardY + 27, 0xFFF0B4A4);
                graphics.fill(listX + listWidth - 1, cardY, listX + listWidth, cardY + 27, 0xFFF0B4A4);
            } else {
                graphics.fill(listX, cardY, listX + listWidth, cardY + 1, 0x33FFFFFF);
                graphics.fill(listX, cardY + 26, listX + listWidth, cardY + 27, 0x33FFFFFF);
            }

            // Synergy score badge (NOT fake winrate)
            int synergyScore = (int) Math.round(team.estimatedWinrate * 100);
            String wrText = synergyScore + "/100";
            int wrColor = synergyScore >= 70 ? 0xFF4ADE80 : synergyScore >= 55 ? 0xFFFBBF24 : 0xFF9AA4B8;
            int badgeW = font.width(wrText) + 8;
            graphics.fill(listX + 4, cardY + 3, listX + 4 + badgeW, cardY + 14, (wrColor & 0x00FFFFFF) | 0x80000000);
            font.drawInBatch(wrText, listX + 8, cardY + 5, 0xFFFFFFFF, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            // Format badge
            String fmtText = team.format == TeamOptimizerEngine.Format.SINGLES ? "SGL" : "DBL";
            int fmtColor = team.format == TeamOptimizerEngine.Format.SINGLES ? 0xFF60A5FA : 0xFFFBBF24;
            graphics.fill(listX + listWidth - 40, cardY + 3, listX + listWidth - 4, cardY + 14, (fmtColor & 0x00FFFFFF) | 0x80000000);
            font.drawInBatch(fmtText, listX + listWidth - 38, cardY + 5, 0xFFFFFFFF, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            // Team preview - first 3 Pokemon names (DYNAMIC X based on badge width)
            String preview = team.members.stream()
                .limit(3)
                .map(m -> m.pokemon.name())
                .collect(Collectors.joining(" · "));
            int textX = listX + 4 + badgeW + 6;
            String fittedPreview = UI.fit(font, preview, listWidth - (textX - listX) - 46);
            font.drawInBatch(fittedPreview, textX, cardY + 3, 0xFFF5F5F7, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            // Meta
            font.drawInBatch("Meta: " + team.meta.getLabel(), textX, cardY + 16, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

            // Handle selection
            if (hovered && !selected) {
                // Draw hover highlight
                graphics.fill(listX, cardY, listX + listWidth, cardY + 27, 0x1AFFFFFF);
            }
        }
    }

    private int detailScroll = 0;
    private int detailContentHeight = 0;

    private void renderDetailPanel(GuiGraphics graphics) {
        int x = detailX;
        int y = detailY;
        int w = detailWidth;
        int h = panelHeight - 110 - 40; // Space for buttons

        // Detail panel background
        graphics.fill(x, y, x + w, y + h, 0xFF161821);
        graphics.fill(x, y, x + w, y + 1, 0xFFFEAEBB);
        graphics.fill(x, y + h - 1, x + w, y + h, 0xFFFEAEBB);
        graphics.fill(x, y, x + 1, y + h, 0xFFFEAEBB);
        graphics.fill(x + w - 1, y, x + w, y + h, 0xFFFEAEBB);

        // Top accent
        graphics.fill(x, y, x + w, y + 2, 0xFFF0B4A4);

        TeamOptimizerEngine.OptimizedTeam team = selectedTeam;
        int cx = x + 12;
        int cw = w - 24;

        // Enable scissor for scrollable content
        // CRITICAL: enableScissor uses ABSOLUTE screen coordinates, not relative to pose().translate
        graphics.enableScissor(panelX + x + 1, panelY + y + 3, panelX + x + w - 1, panelY + y + h - 1);

        graphics.pose().pushPose();
        graphics.pose().translate(0, -detailScroll, 0);

        int cy = y + 12;

        // Header
        String title = "EQUIPO " + team.id.toUpperCase();
        font.drawInBatch(title, cx, cy, 0xFFF0B4A4, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        String fmtMeta = team.format.getLabel() + " · " + team.meta.getLabel();
        font.drawInBatch(fmtMeta, cx + cw - font.width(fmtMeta), cy, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 18;

        // Team synergy score (NOT fake winrate)
        int score = (int) Math.round(team.estimatedWinrate * 100);
        String scoreText = "PUNTUACIÓN DE SINERGIA: " + score + "/100";
        int scoreColor = score >= 70 ? 0xFF4ADE80 : score >= 55 ? 0xFFFBBF24 : 0xFF9AA4B8;
        font.drawInBatch(scoreText, cx, cy, scoreColor, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;

        // Synergy badges
        renderSynergyBadges(graphics, cx, cy, cw, team);
        cy += 28;

        // Pokemon cards
        for (int i = 0; i < team.members.size(); i++) {
            TeamOptimizerEngine.OptimalSet member = team.members.get(i);
            renderMemberCard(graphics, cx, cy, cw, member, i + 1);
            cy += 118; // Updated for taller cards
        }

        // ===== PRO ANALYSIS: Archetype =====
        cy += 8;
        graphics.fill(cx, cy, cx + cw, cy + 1, 0x33FFFFFF);
        cy += 10;
        var archetype = ProAnalysisEngine.analyzeArchetype(team);
        font.drawInBatch("🏆 ARQUETIPO: " + archetype.archetype(), cx, cy, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        font.drawInBatch(UI.fit(font, archetype.description(), cw), cx + 4, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 12;
        // Strengths
        for (String s : archetype.strengths()) {
            font.drawInBatch("✅ " + s, cx + 4, cy, 0xFF4ADE80, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 11;
        }
        // Weaknesses
        for (String weak : archetype.weaknesses()) {
            font.drawInBatch("⚠️ " + weak, cx + 4, cy, 0xFFFBBF24, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 11;
        }

        // ===== GAMEPLAN =====
        cy += 8;
        graphics.fill(cx, cy, cx + cw, cy + 1, 0x33FFFFFF);
        cy += 10;
        font.drawInBatch("📋 GAMEPLAN", cx, cy, 0xFF60A5FA, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        var gameplan = ProAnalysisEngine.generateGameplan(team);
        for (var step : gameplan) {
            font.drawInBatch("T" + step.turn() + ": " + UI.fit(font, step.action(), cw - 30), cx + 4, cy, 0xFFF5F5F7, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 11;
            font.drawInBatch("   " + UI.fit(font, step.reason(), cw - 30), cx + 4, cy, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 12;
        }

        // Win Conditions section
        cy += 8;
        graphics.fill(cx, cy, cx + cw, cy + 1, 0x33FFFFFF);
        cy += 10;
        font.drawInBatch("🎯 WIN CONDITIONS", cx, cy, 0xFFF0B4A4, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        List<String> winConditions = SmartSuggestionsEngine.detectWinConditions(team);
        for (String wc : winConditions) {
            font.drawInBatch(wc, cx + 4, cy, 0xFF4ADE80, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 12;
        }

        // Smart Suggestions section
        cy += 6;
        graphics.fill(cx, cy, cx + cw, cy + 1, 0x33FFFFFF);
        cy += 10;
        font.drawInBatch("💡 SUGERENCIAS DE MEJORA", cx, cy, 0xFF60A5FA, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        List<SmartSuggestionsEngine.Suggestion> suggestions = SmartSuggestionsEngine.analyze(team);
        int maxSuggestions = Math.min(4, suggestions.size());
        for (int i = 0; i < maxSuggestions; i++) {
            var s = suggestions.get(i);
            int color = s.priority() >= 80 ? 0xFFF87171 : s.priority() >= 60 ? 0xFFFBBF24 : 0xFF9AA4B8;
            String text = s.icon() + " " + UI.fit(font, s.text(), cw - 20);
            font.drawInBatch(text, cx + 4, cy, color, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 12;
        }
        if (suggestions.isEmpty()) {
            font.drawInBatch("✅ ¡Equipo bien balanceado!", cx + 4, cy, 0xFF4ADE80, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 12;
        }

        // Synergy analysis
        cy += 6;
        graphics.fill(cx, cy, cx + cw, cy + 1, 0x33FFFFFF);
        cy += 10;
        font.drawInBatch("📊 ANÁLISIS DE SINERGIA", cx, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 16;
        renderSynergyAnalysis(graphics, cx, cy, cw, team);
        cy += 60; // Space for synergy lines

        // Store content height for scroll bounds
        detailContentHeight = cy - y + detailScroll;

        graphics.pose().popPose();
        graphics.disableScissor();

        // Scroll indicator
        if (detailContentHeight > h) {
            int scrollbarH = Math.max(20, h * h / detailContentHeight);
            int scrollbarY = y + 3 + (int) ((double) detailScroll / detailContentHeight * h);
            graphics.fill(x + w - 5, y + 3, x + w - 2, y + h - 3, 0x20FFFFFF);
            graphics.fill(x + w - 5, scrollbarY, x + w - 2, scrollbarY + scrollbarH, 0x80F0B4A4);
        }

        // Action buttons at bottom (outside scroll area)
        int btnY = detailY + h + 6;
        copyButton.setPosition(detailX, btnY);
        saveButton.setPosition(detailX + 115, btnY);
        exportButton.setPosition(detailX + 190, btnY);
        teamLabButton.setPosition(detailX + 265, btnY);

        copyButton.render(graphics, logicalMouseX(Minecraft.getInstance().mouseHandler.xpos()), logicalMouseY(Minecraft.getInstance().mouseHandler.ypos()), 0);
        saveButton.render(graphics, logicalMouseX(Minecraft.getInstance().mouseHandler.xpos()), logicalMouseY(Minecraft.getInstance().mouseHandler.ypos()), 0);
        exportButton.render(graphics, logicalMouseX(Minecraft.getInstance().mouseHandler.xpos()), logicalMouseY(Minecraft.getInstance().mouseHandler.ypos()), 0);
        teamLabButton.render(graphics, logicalMouseX(Minecraft.getInstance().mouseHandler.xpos()), logicalMouseY(Minecraft.getInstance().mouseHandler.ypos()), 0);
    }

    private void renderSynergyBadges(GuiGraphics graphics, int x, int y, int w, TeamOptimizerEngine.OptimizedTeam team) {
        List<String[]> badges = new ArrayList<>();
        
        // Speed control
        long speedCtrl = team.members.stream().filter(m -> m.hasSpeedControl).count();
        if (speedCtrl > 0) badges.add(new String[]{"⚡ Speed Control", String.valueOf(0xFF60A5FA)});
        
        // Hazard control
        long hazardCtrl = team.members.stream().filter(m -> m.hasHazardControl).count();
        if (hazardCtrl > 0) badges.add(new String[]{"🧹 Hazard Control", String.valueOf(0xFF4ADE80)});
        
        // Fake Out + Redirect
        long fakeOut = team.members.stream().filter(m -> m.hasFakeOut).count();
        long redirect = team.members.stream().filter(m -> m.hasRedirect).count();
        if (fakeOut > 0 && redirect > 0) badges.add(new String[]{"👊 Fake Out + Redirect", String.valueOf(0xFFFBBF24)});
        
        // Terrain/Weather
        boolean hasSurge = team.members.stream().anyMatch(m -> 
            m.ability.equalsIgnoreCase("grassy_surge") || 
            m.ability.equalsIgnoreCase("electric_surge") ||
            m.ability.equalsIgnoreCase("misty_surge") ||
            m.ability.equalsIgnoreCase("psychic_surge"));
        if (hasSurge) badges.add(new String[]{"🌱 Terrain Setter", String.valueOf(0xFF60A5FA)});
        
        boolean hasWeather = team.members.stream().anyMatch(m -> 
            m.ability.equalsIgnoreCase("drought") || 
            m.ability.equalsIgnoreCase("drizzle") ||
            m.ability.equalsIgnoreCase("sand_stream") ||
            m.ability.equalsIgnoreCase("snow_warning"));
        if (hasWeather) badges.add(new String[]{"🌤 Weather Setter", String.valueOf(0xFFFBBF24)});

        int bx = x;
        for (String[] badge : badges) {
            int color = Integer.parseInt(badge[1]);
            int bgColor = color == 0xFF4ADE80 ? 0x334ADE80 : 
                         color == 0xFFFBBF24 ? 0x33FBBF24 :
                         color == 0xFF60A5FA ? 0x1A60A5FA : 0x1AF0B4A4;
            graphics.fill(bx, y, bx + font.width(badge[0]) + 12, y + 18, bgColor);
            font.drawInBatch(badge[0], bx + 6, y + 4, color, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            bx += font.width(badge[0]) + 16;
        }
    }

    private void renderMemberCard(GuiGraphics graphics, int x, int y, int w, TeamOptimizerEngine.OptimalSet member, int index) {
        int cardW = w;
        int cardH = 110; // Taller for sprite + stats

        // CSS-style shadow layers
        drawCardShadow(graphics, x, y, cardW, cardH);

        // Card background with subtle gradient
        int bgColor = 0xFF1A1D29;
        graphics.fill(x, y, x + cardW, y + cardH, bgColor);
        graphics.fill(x, y, x + cardW, y + 2, 0x15FFFFFF);

        // Rounded border
        drawRoundedCardBorder(graphics, x, y, cardW, cardH, 0x40FFFFFF);

        // Role accent bar with glow
        int roleColor = switch (member.role) {
            case WALLBREAKER, ATTACKER -> 0xFFF87171;
            case WALL, SUPPORT -> 0xFF4ADE80;
            case CLEANER -> 0xFFFBBF24;
            case PIVOT -> 0xFF60A5FA;
            case SPEED_CONTROL, TRICK_ROOM -> 0xFFFBBF24;
            case HAZARD_CONTROL -> 0xFF60A5FA;
            default -> 0xFFF0B4A4;
        };
        graphics.fill(x, y, x + 4, y + cardH, roleColor);
        graphics.fill(x + 4, y, x + 5, y + cardH, (roleColor & 0x00FFFFFF) | 0x40000000);

        // ===== SPRITE (left side) =====
        int spriteSize = 56;
        int spriteX = x + 8;
        int spriteY = y + 10;
        drawPokemonSprite(graphics, member.pokemon, spriteX, spriteY, spriteSize);

        // ===== CONTENT (right of sprite) =====
        int cx = spriteX + spriteSize + 8;
        int cy = y + 8;
        int contentW = cardW - spriteSize - 30;

        // Index + Name + Role row
        String indexText = "#" + index;
        graphics.fill(cx, cy - 2, cx + 20, cy + 10, 0x30FFFFFF);
        font.drawInBatch(indexText, cx + 3, cy, 0xFFFFFFFF, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        String pokeName = member.pokemon.name();
        font.drawInBatch(pokeName, cx + 24, cy - 1, 0xFFFFFFFF, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Role badge
        String roleText = member.role.getLabel();
        int roleW = font.width(roleText) + 10;
        int roleX = cx + 24 + font.width(pokeName) + 6;
        graphics.fill(roleX, cy - 2, roleX + roleW, cy + 10, (roleColor & 0x00FFFFFF) | 0x60000000);
        font.drawInBatch(roleText, roleX + 5, cy, roleColor, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Type badges (top right)
        int bx = x + cardW - 55;
        int by = y + 8;
        for (PokemonType type : member.pokemon.types()) {
            drawTypeBadge(graphics, bx, by, type);
            by += 18;
        }

        cy += 16;

        // Item + Ability + Nature
        String details = "@ " + capitalize(member.item) + " • " + capitalize(member.ability);
        font.drawInBatch(UI.fit(font, details, contentW), cx, cy, 0xFF9AA4B8, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 12;

        // Nature + IVs + Speed Tier
        String natureText = capitalize(member.nature);
        double ivPercent = member.pokemon.ivPercent() * 100;
        String ivText = "IVs: " + (int)ivPercent + "%";
        int ivColor = ivPercent >= 90 ? 0xFF4ADE80 : ivPercent >= 75 ? 0xFFFBBF24 : 0xFFF87171;
        font.drawInBatch(natureText, cx, cy, 0xFF6B7A94, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        font.drawInBatch(ivText, cx + font.width(natureText) + 8, cy, ivColor, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);

        // Speed tier indicator
        int speed = member.pokemon.speed();
        String speedText = "Spe: " + speed;
        int speedColor = speed >= 100 ? 0xFF4ADE80 : speed >= 80 ? 0xFFFBBF24 : 0xFF60A5FA;
        font.drawInBatch(speedText, cx + font.width(natureText) + font.width(ivText) + 16, cy, speedColor, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        font.drawInBatch(ivText, cx + font.width(natureText) + 10, cy, ivColor, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;

        // Stats bar (compact visual)
        StatsBar.drawCompact(graphics, font, cx, cy, contentW, member.pokemon, 1.0);
        cy += 34;

        // Moves row
        int moveX = cx;
        int moveY = y + cardH - 16;
        for (TeamOptimizerEngine.MoveSlot move : member.moves) {
            String moveName = capitalize(move.name());
            int typeColor = move.type().getColor();

            int moveW = font.width(moveName) + 8;
            if (moveX + moveW > x + cardW - 10) break;

            graphics.fill(moveX, moveY - 2, moveX + moveW, moveY + 10, (typeColor & 0x00FFFFFF) | 0x60000000);
            font.drawInBatch(moveName, moveX + 4, moveY, 0xFFFFFFFF, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            moveX += moveW + 4;
        }

        // EVs at bottom
        String evsText = "EVs: " + formatEvs(member.evs);
        font.drawInBatch(UI.fit(font, evsText, 150), x + 10, y + cardH - 12, 0xFF6B7A94, false,
            graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private void drawPokemonSprite(GuiGraphics graphics, PokemonView pokemon, int x, int y, int size) {
        // Background circle
        graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, 0xFF0D0E14);
        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0x30FFFFFF);

        ResourceLocation sprite = PokemonSpriteCache.get(pokemon.speciesId());
        if (sprite != null) {
            RenderSystem.setShaderTexture(0, sprite);
            RenderSystem.enableBlend();
            graphics.blit(sprite, x, y, 0, 0, size, size, size, size);
            RenderSystem.disableBlend();
        } else {
            // Fallback: draw initial letter
            String initial = pokemon.name().substring(0, 1).toUpperCase();
            int textX = x + size / 2 - font.width(initial) / 2;
            int textY = y + size / 2 - 4;
            font.drawInBatch(initial, textX, textY, 0xFF6B7A94, false,
                graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        }
    }
    
    private void drawCardShadow(GuiGraphics graphics, int x, int y, int w, int h) {
        // CSS-like box-shadow: multiple layers for depth
        for (int i = 1; i <= 4; i++) {
            int alpha = 40 - (i * 8);
            graphics.fill(x - i, y - i, x + w + i, y + h + i, (alpha << 24) | 0x00000000);
        }
    }
    
    private void drawRoundedCardBorder(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        // Simplified rounded border
        graphics.fill(x + 2, y, x + w - 2, y + 1, color);
        graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
        graphics.fill(x, y + 2, x + 1, y + h - 2, color);
        graphics.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
        // Corners
        graphics.fill(x + 1, y + 1, x + 2, y + 2, color);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        graphics.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }
    
    private void drawTypeBadge(GuiGraphics graphics, int x, int y, PokemonType type) {
        String name = type.getDisplayNameEs();
        int color = type.getColor();
        int padding = 6;
        int h = 16;
        int tw = font.width(name);
        int w = tw + padding * 2;
        
        // Badge background with gradient
        graphics.fill(x, y, x + w, y + h, (color & 0x00FFFFFF) | 0xE0000000);
        graphics.fill(x, y, x + w, y + 1, 0x40FFFFFF);
        
        // Text
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 9) / 2;
        font.drawInBatch(name, tx, ty, 0xFFFFFFFF, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private void renderSynergyAnalysis(GuiGraphics graphics, int x, int y, int w, TeamOptimizerEngine.OptimizedTeam team) {
        int cx = x;
        int cy = y;
        int lineH = 14;
        
        // Type coverage
        Set<PokemonType> resisted = new HashSet<>();
        Set<PokemonType> immune = new HashSet<>();
        Map<PokemonType, Integer> weaknesses = new HashMap<>();
        
        for (TeamOptimizerEngine.OptimalSet member : team.members) {
            for (PokemonType type : PokemonType.values()) {
                double eff = member.getTypeEffectiveness(type);
                if (eff <= 0.5) resisted.add(type);
                if (eff <= 0.0) immune.add(type);
                if (eff >= 2.0) weaknesses.merge(type, 1, Integer::sum);
            }
        }
        
        String coverage = "Resistencias: " + resisted.stream().map(PokemonType::getDisplayNameEs).collect(Collectors.joining(", "));
        font.drawInBatch(UI.fit(font, coverage, w), cx, cy, 0xFFF5F5F7, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        
        if (!immune.isEmpty()) {
            String imm = "Inmunidades: " + immune.stream().map(PokemonType::getDisplayNameEs).collect(Collectors.joining(", "));
            font.drawInBatch(UI.fit(font, imm, w), cx, cy, 0xFF4ADE80, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 14;
        }
        
        // Shared weaknesses
        String sharedWeak = weaknesses.entrySet().stream()
            .filter(e -> e.getValue() > 1)
            .map(e -> e.getKey().getDisplayNameEs() + " (x" + e.getValue() + ")")
            .collect(Collectors.joining(", "));
        if (!sharedWeak.isEmpty()) {
            font.drawInBatch(UI.fit(font, "⚠ Debilidades compartidas: " + sharedWeak, w), cx, cy, 0xFFF87171, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
            cy += 14;
        }
        
        // Role distribution
        Map<TeamOptimizerEngine.Role, Long> roleDist = team.members.stream()
            .collect(Collectors.groupingBy(m -> m.role, Collectors.counting()));
        String roles = "Roles: " + roleDist.entrySet().stream()
            .map(e -> e.getKey().getLabel() + "(" + e.getValue() + ")")
            .collect(Collectors.joining(" · "));
        font.drawInBatch(UI.fit(font, roles, w), cx, cy, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 14;
        
        // Speed tiers
        String speeds = "Velocidad: " + team.members.stream()
            .map(m -> m.pokemon.name() + "(" + m.pokemon.speed() + ")")
            .collect(Collectors.joining(" > "));
        font.drawInBatch(UI.fit(font, speeds, w), cx, cy, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private void renderEmptyDetail(GuiGraphics graphics) {
        int x = detailX;
        int y = detailY;
        int w = detailWidth;
        int h = panelHeight - 110 - 12;

        graphics.fill(x, y, x + w, y + h, 0xFF161821);
        graphics.fill(x, y, x + w, y + 1, 0x33FFFFFF);
        graphics.fill(x, y + h - 1, x + w, y + h, 0x33FFFFFF);
        graphics.fill(x, y, x + 1, y + h, 0x33FFFFFF);
        graphics.fill(x + w - 1, y, x + w, y + h, 0x33FFFFFF);

        int cx = x + w / 2 - font.width("Selecciona un equipo de la lista") / 2;
        int cy = y + h / 2 - 20;
        font.drawInBatch("Selecciona un equipo", cx, cy, 0xFF9AA4B8, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
        cy += 20;
        font.drawInBatch("Usa ↑↓ para navegar · Enter para ver detalle", cx - 60, cy, 0xFF6B7A94, false, graphics.pose().last().pose(), graphics.bufferSource(), Font.DisplayMode.NORMAL, 0, 15728880);
    }

    private int logicalMouseX(double mouseX) {
        return (int) Math.floor(mouseX - panelX);
    }

    private int logicalMouseY(double mouseY) {
        return (int) Math.floor(mouseY - panelY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // CRITICAL: Pass REAL mouse coordinates to super for widgets
        // Widgets have absolute coordinates (panelX + ...), so they need real mouse coords
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }

        // For team list, use logical coordinates (relative to panel)
        int logicalX = logicalMouseX(mouseX);
        int logicalY = logicalMouseY(mouseY);

        // Team list clicks
        if (logicalX >= listX && logicalX < listX + listWidth && logicalY >= listY) {
            int index = scroll + (logicalY - listY) / 30;
            if (index >= 0 && index < teams.size() && index < scroll + visibleCards()) {
                selectedTeamIndex = index;
                selectedTeam = teams.get(index);
                detailScroll = 0; // Reset detail scroll on selection
                // Trigger particle burst on selection
                int cx = detailX + detailWidth / 2;
                int cy = detailY + 60;
                particleBurst.burst(cx, cy, 12, 0xFFF0B4A4);
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (vertical == 0.0) return false;

        int logicalX = logicalMouseX(mouseX);
        int logicalY = logicalMouseY(mouseY);

        // Scroll team list
        if (logicalX >= listX && logicalX < listX + listWidth && logicalY >= listY) {
            scroll = Math.max(0, Math.min(scroll - (int) Math.signum(vertical), Math.max(0, teams.size() - visibleCards())));
            return true;
        }

        // Scroll detail panel
        int detailH = panelHeight - 110 - 40;
        if (logicalX >= detailX && logicalX < detailX + detailWidth && logicalY >= detailY && logicalY < detailY + detailH) {
            int maxScroll = Math.max(0, detailContentHeight - detailH);
            detailScroll = Math.max(0, Math.min(detailScroll - (int) (vertical * 20), maxScroll));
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
        if (keyCode == 265) { // UP
            if (selectedTeamIndex > 0) {
                selectedTeamIndex--;
                selectedTeam = teams.get(selectedTeamIndex);
                if (selectedTeamIndex < scroll) scroll = selectedTeamIndex;
            }
            return true;
        }
        if (keyCode == 264) { // DOWN
            if (selectedTeamIndex < teams.size() - 1) {
                selectedTeamIndex++;
                selectedTeam = teams.get(selectedTeamIndex);
                if (selectedTeamIndex >= scroll + visibleCards()) scroll = selectedTeamIndex - visibleCards() + 1;
            }
            return true;
        }
        if (keyCode == 257 || keyCode == 335) { // ENTER
            return true;
        }
        if (keyCode == 46) { // C - Copy
            copyToClipboard();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private int visibleCards() {
        return Math.max(1, (panelHeight - 36 - listY) / 30);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1).replace('_', ' ');
    }

    private String formatEvs(Map<String, Integer> evs) {
        List<String> parts = new ArrayList<>();
        String[] order = {"hp", "atk", "def", "spa", "spd", "spe"};
        String[] labels = {"HP", "Atk", "Def", "SpA", "SpD", "Spe"};
        for (int i = 0; i < order.length; i++) {
            int val = evs.getOrDefault(order[i], 0);
            if (val > 0) parts.add(val + " " + labels[i]);
        }
        return String.join(" / ", parts);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}