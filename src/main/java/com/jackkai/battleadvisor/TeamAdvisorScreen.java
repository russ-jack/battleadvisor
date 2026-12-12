package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Wikipad-inspired party/PC matchup planner. */
public final class TeamAdvisorScreen extends Screen {
    private static final int BG = 0xF2111116;
    private static final int CARD = 0xFF1B1B23;
    private static final int CARD_SELECTED = 0xFF24343A;
    private static final int BORDER = 0xFFFEAEBB;
    private static final int TEXT = 0xFFF2F2F5;
    private static final int MUTED = 0xFF9A9AA5;
    private static final int GREEN = 0xFF7CFC9A;
    private static final int CYAN = 0xFF7FD8FF;
    private static final int YELLOW = 0xFFFFD966;
    private static final int RED = 0xFFFF6B6B;

    private enum Source {
        ALL("Todo"), PARTY("Equipo"), PC("PC");

        private final String label;

        Source(String label) {
            this.label = label;
        }
    }

    private final List<PokemonType> selectedTypes = new ArrayList<>();
    private final Map<PokemonType, Button> typeButtons = new LinkedHashMap<>();
    private Source source = Source.ALL;
    private List<TeamAdvisorEngine.Candidate> recommendations = List.of();
    private TeamAdvisorEngine.Candidate bestPc;
    private int pcCount;
    private int selectedIndex;
    private int scroll;
    private boolean ivFilterEnabled = false; // Solo IVs > 90%
    private Button ivFilterButton;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listX;
    private int listY;
    private int listWidth;
    private int pcStripY;
    private int screenPanelX;
    private int screenPanelY;
    private double teamScale = 1.0D;
    private boolean draggingPanel;
    private HudLayout.ResizeSession resizeSession;
    private double dragMouseOffsetX;
    private double dragMouseOffsetY;

    private TeamAdvisorScreen() {
        super(Component.literal("Battle Advisor · Team Lab"));
        RaidAdvisor.RaidInfo raid = RaidAdvisor.currentRaid(Minecraft.getInstance().screen);
        if (raid != null) {
            selectedTypes.addAll(raid.types());
        } else {
            BattleSnapshot snapshot = BattleStateTracker.INSTANCE.getSnapshot();
            if (snapshot != null && snapshot.opponentActive() != null) {
                selectedTypes.addAll(snapshot.opponentActive().types());
            }
        }
    }

    public static void open(Minecraft client) {
        client.setScreen(new TeamAdvisorScreen());
    }

    @Override
    protected void init() {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        teamScale = HudLayout.clampScale(config.teamScale);
        panelWidth = 560;
        panelHeight = 320;
        if (config.teamCustomPosition) {
            screenPanelX = config.teamX;
            screenPanelY = config.teamY;
        } else {
            screenPanelX = (int) Math.round((width - panelWidth * teamScale) / 2.0D);
            screenPanelY = (int) Math.round((height - panelHeight * teamScale) / 2.0D);
        }
        // All widgets use logical coordinates. Render and mouse input share the
        // same translation/scale, so buttons remain aligned at every zoom.
        panelX = 0;
        panelY = 0;
        listX = 12;
        listY = 106;
        listWidth = Math.min(242, panelWidth / 2 - 10);
        pcStripY = listY - 20;
        typeButtons.clear();

        int buttonWidth = Math.min(50, (panelWidth - 40) / 9);
        int index = 0;
        for (PokemonType type : PokemonType.values()) {
            int row = index / 9;
            int column = index % 9;
            int x = panelX + 12 + column * (buttonWidth + 3);
            int y = panelY + 30 + row * 19;
            Button button = Button.builder(
                Component.literal(type.getDisplayNameEs()),
                pressed -> toggleType(type)
            ).bounds(x, y, buttonWidth, 15).build();
            typeButtons.put(type, button);
            addRenderableWidget(button);
            index++;
        }

        int sourceY = panelY + panelHeight - 25;
        addRenderableWidget(Button.builder(
            Component.literal(source.label),
            pressed -> cycleSource()
        ).bounds(panelX + 40, sourceY, 72, 17).build());
        ivFilterButton = Button.builder(
            Component.literal(ivFilterEnabled ? "IVs > 90% ✓" : "IVs > 90%"),
            pressed -> {
                ivFilterEnabled = !ivFilterEnabled;
                ivFilterButton.setMessage(Component.literal(ivFilterEnabled ? "IVs > 90% ✓" : "IVs > 90%"));
                recompute();
            }
        ).bounds(panelX + 120, sourceY, 78, 17).build();
        addRenderableWidget(ivFilterButton);
        addRenderableWidget(Button.builder(
            Component.literal("Actualizar"),
            pressed -> recompute()
        ).bounds(panelX + 205, sourceY, 78, 17).build());
        addRenderableWidget(Button.builder(
            Component.literal("Cerrar"),
            pressed -> onClose()
        ).bounds(panelX + panelWidth - 160, sourceY, 64, 17).build());
        recompute();
    }

    private void toggleType(PokemonType type) {
        if (selectedTypes.contains(type)) {
            selectedTypes.remove(type);
        } else {
            if (selectedTypes.size() >= 2) {
                selectedTypes.remove(0);
            }
            selectedTypes.add(type);
        }
        recompute();
    }

    private void cycleSource() {
        source = switch (source) {
            case ALL -> Source.PARTY;
            case PARTY -> Source.PC;
            case PC -> Source.ALL;
        };
        // Rebuild only the source button label on the next init; rebuilding the
        // screen keeps layout and all widgets synchronized after a resize too.
        init(Minecraft.getInstance(), width, height);
    }

    private void recompute() {
        List<PokemonView> partyViews = BattleStateTracker.INSTANCE.getPartyViews();
        List<PokemonView> pcViews = BattleStateTracker.INSTANCE.getPcViews();
        
        if (ivFilterEnabled) {
            partyViews = partyViews.stream().filter(p -> averageIvPercent(p) >= 90.0).toList();
            pcViews = pcViews.stream().filter(p -> averageIvPercent(p) >= 90.0).toList();
        }
        
        List<TeamAdvisorEngine.Candidate> party = TeamAdvisorEngine.recommend(partyViews, selectedTypes, 40);
        List<TeamAdvisorEngine.Candidate> pc = TeamAdvisorEngine.recommend(pcViews, selectedTypes, 40);
        pcCount = pcViews.size();
        bestPc = pc.isEmpty() ? null : pc.get(0);

        List<TeamAdvisorEngine.Candidate> combined = new ArrayList<>();
        if (source != Source.PC) {
            combined.addAll(party);
        }
        if (source != Source.PARTY) {
            combined.addAll(pc);
        }
        combined.sort(Comparator.comparingDouble(TeamAdvisorEngine.Candidate::score).reversed());
        recommendations = combined.size() > 40 ? List.copyOf(combined.subList(0, 40)) : List.copyOf(combined);
        selectedIndex = recommendations.isEmpty() ? -1 : Math.min(selectedIndex, recommendations.size() - 1);
        if (selectedIndex < 0 && !recommendations.isEmpty()) {
            selectedIndex = 0;
        }
        scroll = Math.max(0, Math.min(scroll, Math.max(0, recommendations.size() - visibleCards())));
    }
    
    private double averageIvPercent(PokemonView p) {
        Map<String, Integer> stats = p.baseStats();
        if (stats.isEmpty()) return 100.0;
        int sum = stats.values().stream().mapToInt(Integer::intValue).sum();
        return (double) sum / (stats.size() * 31.0) * 100.0;
    }

    private void selectBestPc() {
        if (bestPc == null || selectedTypes.isEmpty()) {
            return;
        }
        if (source == Source.PARTY) {
            source = Source.ALL;
            init(Minecraft.getInstance(), width, height);
        }
        for (int index = 0; index < recommendations.size(); index++) {
            if (recommendations.get(index) == bestPc) {
                selectedIndex = index;
                if (selectedIndex < scroll) {
                    scroll = selectedIndex;
                } else if (selectedIndex >= scroll + visibleCards()) {
                    scroll = selectedIndex - visibleCards() + 1;
                }
                return;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.pose().pushPose();
        graphics.pose().translate(screenPanelX, screenPanelY, 0.0D);
        graphics.pose().scale((float) teamScale, (float) teamScale, 1.0F);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, BG);
        drawBorder(graphics, panelX, panelY, panelWidth, panelHeight, BORDER);
        graphics.drawString(font, "BATTLE ADVISOR · TEAM LAB · " + Math.round(teamScale * 100.0D) + "%",
            panelX + 12, panelY + 10, BORDER, false);
        String target = selectedTypes.isEmpty()
            ? "Sin objetivo: elige los tipos del jefe"
            : "Objetivo: " + selectedTypes.stream().map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("");
        graphics.drawString(font, fit(target, panelWidth - 242), panelX + 230, panelY + 10,
            selectedTypes.isEmpty() ? YELLOW : MUTED, false);
        String guide;
        if (selectedTypes.isEmpty()) {
            guide = "1. Marca los tipos del jefe para una recomendación real";
        } else {
            TypeMatchupGuide.Summary matchups = TypeMatchupGuide.against(selectedTypes);
            guide = "Ataca con: " + TypeMatchupGuide.format(matchups.effectiveAttacks(), 4);
            if (!matchups.immuneAttacks().isEmpty()) {
                guide += " · 0x del jefe: " + TypeMatchupGuide.format(matchups.immuneAttacks(), 2);
            }
        }
        graphics.drawString(font, fit(guide, panelWidth - 24), listX, listY - 32,
            selectedTypes.isEmpty() ? YELLOW : GREEN, false);
        renderBestPc(graphics);

        for (Map.Entry<PokemonType, Button> entry : typeButtons.entrySet()) {
            if (selectedTypes.contains(entry.getKey())) {
                Button button = entry.getValue();
                drawBorder(graphics, button.getX() - 1, button.getY() - 1, button.getWidth() + 2, button.getHeight() + 2, entry.getKey().getColor());
            }
        }

        renderCards(graphics);
        renderDetails(graphics);
        String footer = BattleAdvisorConfig.get().beginnerMode
            ? "2x súper eficaz · 0.5x poco eficaz · 0x no afecta"
            : "Esquinas: tamaño · rueda: lista/zoom · 2x/4x mejor · 0x evita";
        graphics.drawString(font, fit(footer, panelWidth - 190), panelX + 174, panelY + panelHeight - 20, MUTED, false);
        super.render(graphics, logicalMouseX(mouseX), logicalMouseY(mouseY), delta);
        graphics.pose().popPose();
        HudResizeHandles.draw(
            graphics, screenPanelX, screenPanelY,
            (int) Math.ceil(panelWidth * teamScale), (int) Math.ceil(panelHeight * teamScale));
    }

    private void renderBestPc(GuiGraphics graphics) {
        int right = panelX + panelWidth - 12;
        graphics.fill(listX, pcStripY, right, pcStripY + 15, CARD);
        String text;
        int color;
        if (selectedTypes.isEmpty()) {
            text = pcCount == 0
                ? "PC SIN DATOS · Abre tu PC una vez y pulsa Actualizar"
                : "PC: " + pcCount + " disponibles · elige los tipos del jefe";
            color = pcCount == 0 ? YELLOW : MUTED;
        } else if (bestPc == null) {
            text = "PC SIN DATOS · Abre tu PC una vez y pulsa Actualizar";
            color = YELLOW;
        } else {
            PokemonView pokemon = bestPc.pokemon();
            String location = pokemon.storageLocation().isEmpty() ? "PC" : pokemon.storageLocation();
            String move = bestPc.bestMove() == null ? "Sin ataque usable" : bestPc.bestMove().move().displayNameEs();
            text = "MEJOR PC · " + pokemon.name() + " · " + location + " · " + move + " · clic para ver";
            color = CYAN;
            drawBorder(graphics, listX, pcStripY, right - listX, 15, 0x665FA8B4);
        }
        graphics.drawString(font, fit(text, right - listX - 8), listX + 4, pcStripY + 4, color, false);
    }

    private void renderCards(GuiGraphics graphics) {
        if (recommendations.isEmpty()) {
            String message = source == Source.PC
                ? "Abre tu PC una vez para sincronizar sus Pokémon."
                : "No hay Pokémon vivos para analizar.";
            graphics.drawString(font, message, listX, listY + 10, MUTED, false);
            return;
        }
        int end = Math.min(recommendations.size(), scroll + visibleCards());
        for (int index = scroll; index < end; index++) {
            TeamAdvisorEngine.Candidate candidate = recommendations.get(index);
            int y = listY + (index - scroll) * 30;
            graphics.fill(listX, y, listX + listWidth, y + 27, index == selectedIndex ? CARD_SELECTED : CARD);
            if (index == selectedIndex) {
                drawBorder(graphics, listX, y, listWidth, 27, CYAN);
            }
            PokemonView pokemon = candidate.pokemon();
            int textX = listX + 4;
            ResourceLocation sprite = PokemonSpriteCache.get(pokemon.speciesId());
            if (sprite != null) {
                graphics.blit(sprite, listX + 2, y + 1, 0.0F, 0.0F, 24, 24, 24, 24);
                textX = listX + 29;
            }
            String rank = "#" + (index + 1) + " ";
            String location = pokemon.storageLocation().isEmpty() ? "" : " · " + pokemon.storageLocation();
            
            // Sets seen badge
            PokemonCompetitiveData expert = PokemonCompetitiveData.find(pokemon.speciesId(), pokemon.form());
            String setsBadge = "";
            if (expert != null) {
                int alts = PokemonCompetitiveData.alternatives(pokemon.speciesId()).size();
                int seen = LearningStore.getInstance().hasSpeciesData(pokemon.speciesId()) ? alts : 0;
                if (alts > 0) {
                    setsBadge = " · Sets: " + seen + "/" + alts;
                }
            }
            
            graphics.drawString(font, fit(rank + pokemon.name() + " · Nv" + pokemon.level() + location + setsBadge, listX + listWidth - textX - 4), textX, y + 3, index == 0 ? GREEN : TEXT, false);
            String move = candidate.bestMove() == null ? "Sin ataque usable" : candidate.bestMove().move().displayNameEs();
            graphics.drawString(font, fit(move + " · " + candidate.reasonEs(), listX + listWidth - textX - 4), textX, y + 15, candidate.bestMove() == null ? MUTED : GREEN, false);
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        int x = listX + listWidth + 12;
        int right = panelX + panelWidth - 12;
        if (selectedIndex < 0 || selectedIndex >= recommendations.size()) {
            graphics.drawString(font, "Elige un Pokémon para ver sus movimientos.", x, listY + 10, MUTED, false);
            return;
        }
        TeamAdvisorEngine.Candidate candidate = recommendations.get(selectedIndex);
        PokemonView pokemon = candidate.pokemon();
        graphics.drawString(font, fit(pokemon.name(), right - x), x, listY + 2, CYAN, false);
        String types = pokemon.types().stream().map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("?");
        String location = pokemon.storageLocation().isEmpty()
            ? ""
            : " · " + (BattleAdvisorConfig.get().beginnerMode
                ? BeginnerText.location(pokemon.storageLocation())
                : pokemon.storageLocation());
        graphics.drawString(font, fit("Nv" + pokemon.level() + " · " + types + location, right - x), x, listY + 14, MUTED, false);

        double worstIncoming = 0.0D;
        List<String> incoming = new ArrayList<>();
        for (PokemonType bossType : selectedTypes) {
            double effectiveness = pokemon.effectivenessOf(bossType);
            worstIncoming = Math.max(worstIncoming, effectiveness);
            incoming.add(bossType.getDisplayNameEs() + " " + PokemonType.formatMultiplier(effectiveness));
        }
        graphics.drawString(font, fit("Recibe STAB: " + String.join(" · ", incoming), right - x), x, listY + 26,
            worstIncoming >= 2.0D ? RED : worstIncoming <= 0.5D ? GREEN : MUTED, false);
        graphics.drawString(font, "MOVIMIENTOS SUGERIDOS", x, listY + 43, BORDER, false);
        int row = 0;
        for (TeamAdvisorEngine.MoveAnalysisView move : candidate.moves()) {
            if (row >= 4) {
                break;
            }
            boolean best = move == candidate.bestMove();
            String advice;
            int color;
            if (!move.move().isDamaging()) {
                advice = "APOYO";
                color = CYAN;
            } else if (move.effectiveness() <= 0.0D) {
                advice = "NO USAR";
                color = MUTED;
            } else if (best) {
                advice = "MEJOR";
                color = GREEN;
            } else if (move.effectiveness() < 1.0D) {
                advice = "EVITA";
                color = RED;
            } else {
                advice = "OPCIÓN";
                color = TEXT;
            }
            int y = listY + 56 + row * 22;
            graphics.drawString(font, fit(move.move().displayNameEs() + " · " + advice, right - x), x, y, color, false);
            String result = move.move().isDamaging()
                ? move.effectivenessLabel() + " · " + move.minDamage() + "-" + move.maxDamage()
                : "Sin daño directo";
            graphics.drawString(font, result, x, y + 10, color == RED ? MUTED : color, false);
            row++;
        }
        PokemonCompetitiveData expert = PokemonCompetitiveData.find(pokemon.speciesId(), pokemon.form());
        if (expert != null && (!expert.strategyEs().isEmpty() || !expert.sourceLabelEs().isEmpty())) {
            if (!expert.strategyEs().isEmpty()) {
                graphics.drawString(font, fit("GUÍA: " + expert.roleEs(), right - x), x, listY + 145, CYAN, false);
                graphics.drawString(font, fit(expert.strategyEs(), right - x), x, listY + 157, TEXT, false);
            } else {
                int alternatives = PokemonCompetitiveData.alternatives(pokemon.speciesId()).size();
                graphics.drawString(font, fit("SET: " + expert.setName + " · " + alternatives + " disponibles", right - x),
                    x, listY + 157, CYAN, false);
            }
            graphics.drawString(font, fit("Fuente: " + expert.sourceLabelEs(), right - x), x, listY + 169, MUTED, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int logicalX = logicalMouseX(mouseX);
        int logicalY = logicalMouseY(mouseY);
        if (super.mouseClicked(logicalX, logicalY, button)) {
            return true;
        }
        if (button == 0 && insideActualPanel(mouseX, mouseY)) {
            HudLayout.Corner corner = HudLayout.cornerAt(
                mouseX, mouseY, screenPanelX, screenPanelY,
                (int) Math.ceil(panelWidth * teamScale), (int) Math.ceil(panelHeight * teamScale),
                HudResizeHandles.HIT_SIZE);
            if (corner != null) {
                resizeSession = new HudLayout.ResizeSession(
                    corner, mouseX, mouseY, screenPanelX, screenPanelY,
                    (int) Math.ceil(panelWidth * teamScale), (int) Math.ceil(panelHeight * teamScale), teamScale);
                draggingPanel = false;
                return true;
            }
            if (logicalY < 28) {
                draggingPanel = true;
                dragMouseOffsetX = mouseX - screenPanelX;
                dragMouseOffsetY = mouseY - screenPanelY;
                BattleAdvisorConfig config = BattleAdvisorConfig.get();
                config.teamCustomPosition = true;
                config.teamX = screenPanelX;
                config.teamY = screenPanelY;
                return true;
            }
        }
        if (button == 0 && logicalX >= listX && logicalX < panelX + panelWidth - 12
            && logicalY >= pcStripY && logicalY < pcStripY + 15) {
            selectBestPc();
            return true;
        }
        if (logicalX >= listX && logicalX < listX + listWidth && logicalY >= listY) {
            int index = scroll + (logicalY - listY) / 30;
            if (index >= 0 && index < recommendations.size() && index < scroll + visibleCards()) {
                selectedIndex = index;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (resizeSession != null) {
            HudLayout.ScaledLayout layout = resizeSession.update(mouseX, mouseY, panelWidth, panelHeight);
            BattleAdvisorConfig config = BattleAdvisorConfig.get();
            teamScale = layout.scale();
            screenPanelX = layout.offsetX() + 8;
            screenPanelY = layout.offsetY();
            config.teamCustomPosition = true;
            config.teamX = screenPanelX;
            config.teamY = screenPanelY;
            config.teamScale = teamScale;
            return true;
        }
        if (draggingPanel) {
            BattleAdvisorConfig config = BattleAdvisorConfig.get();
            config.teamCustomPosition = true;
            config.teamX = (int) Math.round(mouseX - dragMouseOffsetX);
            config.teamY = (int) Math.round(mouseY - dragMouseOffsetY);
            screenPanelX = config.teamX;
            screenPanelY = config.teamY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (resizeSession != null && button == 0) {
            resizeSession = null;
            BattleAdvisorConfig.save();
            return true;
        }
        if (draggingPanel && button == 0) {
            draggingPanel = false;
            BattleAdvisorConfig.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (!insideActualPanel(mouseX, mouseY) || vertical == 0.0D) {
            return false;
        }
        int logicalX = logicalMouseX(mouseX);
        int logicalY = logicalMouseY(mouseY);
        if (logicalY < 30 || logicalX >= listX + listWidth + 12) {
            return adjustScale(vertical * 0.05D);
        }
        scroll = Math.max(0, Math.min(scroll - (int) Math.signum(vertical), Math.max(0, recommendations.size() - visibleCards())));
        return true;
    }

    public boolean adjustScale(double delta) {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        double scale = HudLayout.clampScale(teamScale + delta);
        if (Double.compare(scale, teamScale) == 0) {
            return true;
        }
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(
            screenPanelX,
            screenPanelY,
            (int) Math.ceil(panelWidth * teamScale),
            (int) Math.ceil(panelHeight * teamScale),
            panelWidth,
            panelHeight,
            scale
        );
        config.teamCustomPosition = true;
        config.teamX = layout.offsetX() + 8;
        config.teamY = layout.offsetY();
        config.teamScale = layout.scale();
        BattleAdvisorConfig.save();
        init(Minecraft.getInstance(), width, height);
        return true;
    }

    public void resetLayoutView() {
        resizeSession = null;
        draggingPanel = false;
        init(Minecraft.getInstance(), width, height);
    }

    private int logicalMouseX(double mouseX) {
        return (int) Math.floor((mouseX - screenPanelX) / teamScale);
    }

    private int logicalMouseY(double mouseY) {
        return (int) Math.floor((mouseY - screenPanelY) / teamScale);
    }

    private boolean insideActualPanel(double mouseX, double mouseY) {
        return mouseX >= screenPanelX && mouseX < screenPanelX + panelWidth * teamScale
            && mouseY >= screenPanelY && mouseY < screenPanelY + panelHeight * teamScale;
    }

    private int visibleCards() {
        return Math.max(1, (panelY + panelHeight - 36 - listY) / 30);
    }

    private String fit(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String value = text;
        while (value.length() > 1 && font.width(value + "…") > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "…";
    }

    private static void drawBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    @Override
    public void onClose() {
        draggingPanel = false;
        resizeSession = null;
        BattleAdvisorConfig.save();
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
