package com.jackkai.battleadvisor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Pre-battle team builder for singles/doubles.
 * Recommends best 3 (singles) or 4 (doubles) Pokémon from party + PC.
 * Allows cycling through alternative team combinations with Next/Previous.
 */
public final class BattleTeamScreen extends Screen {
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

    private enum Format {
        SINGLES("Singles (3)", 3),
        DOUBLES("Dobles (4)", 4);

        private final String label;
        private final int teamSize;

        Format(String label, int teamSize) {
            this.label = label;
            this.teamSize = teamSize;
        }
    }

    private final List<PokemonView> allPokemon = new ArrayList<>();
    private final List<TeamAdvisorEngine.Candidate> rankedCandidates = new ArrayList<>();
    private Format format = Format.SINGLES;
    private int page = 0; // Each page = one team (3 or 4 Pokémon)
    private int selectedIndex = -1;
    private int panelX;
    private int panelY;
    private int panelWidth = 560;
    private int panelHeight = 380;
    private int listX = 12;
    private int listY = 100;
    private int listWidth = 250;
    private int teamX = 280;
    private int teamY = 100;
    private int teamWidth = 268;
    private int teamHeight = 260;
    private double teamScale = 1.0D;
    private boolean draggingPanel;
    private HudLayout.ResizeSession resizeSession;
    private double dragMouseOffsetX;
    private double dragMouseOffsetY;
    private int screenPanelX;
    private int screenPanelY;

    private BattleTeamScreen() {
        super(Component.literal("Battle Advisor · Team Builder"));
        loadAllPokemon();
        rankCandidates();
    }

    public static void open(Minecraft client) {
        client.setScreen(new BattleTeamScreen());
    }

    private void loadAllPokemon() {
        allPokemon.clear();
        // Party
        for (PokemonView pv : BattleStateTracker.INSTANCE.getPartyViews()) {
            if (pv != null && pv.alive()) {
                allPokemon.add(pv);
            }
        }
        // PC
        for (PokemonView pv : BattleStateTracker.INSTANCE.getPcViews()) {
            if (pv != null && pv.alive()) {
                allPokemon.add(pv);
            }
        }
    }

    private void rankCandidates() {
        // Use a generic "neutral" opponent for ranking - we rank by overall stats + movepool versatility
        // Since we don't know the opponent yet, use a balanced scoring
        rankedCandidates.clear();
        
        PokemonView dummyOpponent = PokemonView.builder()
            .name("Genérico")
            .speciesId("generic")
            .types(List.of(PokemonType.NORMAL))
            .level(50)
            .currentHp(100_000)
            .maxHp(100_000)
            .attack(200)
            .defence(200)
            .specialAttack(200)
            .specialDefence(200)
            .speed(200)
            .playerSide(false)
            .build();

        for (PokemonView candidate : allPokemon) {
            if (candidate == null || !candidate.alive()) continue;

            List<TeamAdvisorEngine.MoveAnalysisView> moves = new ArrayList<>();
            for (MoveData move : candidate.moves()) {
                if (move == null || !move.isUsable()) continue;
                DamageAndMatchupEngine.MoveAnalysis analysis = DamageAndMatchupEngine.analyzeMove(
                    candidate, dummyOpponent, move, BattleConditions.CLEAR);
                moves.add(new TeamAdvisorEngine.MoveAnalysisView(
                    move, analysis.effectiveness(), analysis.minDamage(), analysis.maxDamage()));
            }
            moves.sort(Comparator.comparingInt((TeamAdvisorEngine.MoveAnalysisView v) -> v.maxDamage()).reversed());

            TeamAdvisorEngine.MoveAnalysisView best = moves.stream()
                .filter(v -> v.move() != null && v.move().isDamaging() && v.effectiveness() > 0.0D)
                .max(Comparator.comparingDouble(v -> (v.minDamage() + v.maxDamage()) / 2.0D))
                .orElse(null);

            // Score based on: BST, movepool coverage, HP%, speed
            double bst = candidate.baseStats().values().stream().mapToInt(Integer::intValue).sum();
            double offensive = best == null ? 0.0D : (best.minDamage() + best.maxDamage()) / 2.0D;
            double coverage = moves.stream()
                .filter(v -> v.move() != null && v.move().isDamaging() && v.move().hasKnownType())
                .map(v -> v.move().type())
                .distinct()
                .count();
            double speed = candidate.speed();
            double hpPct = candidate.hpPercent();

            double score = (bst / 600.0D) * 30.0D + offensive / 20.0D + coverage * 5.0D + speed / 50.0D + hpPct * 20.0D;

            String reason = best == null
                ? "Sin ataque dañino"
                : best.move().displayNameEs() + " · " + best.effectivenessLabel() + " · " + coverage + " tipos cobertura";

            rankedCandidates.add(new TeamAdvisorEngine.Candidate(
                candidate, List.copyOf(moves), best, score, reason));
        }
        rankedCandidates.sort(Comparator.comparingDouble(TeamAdvisorEngine.Candidate::score).reversed());
    }

    @Override
    protected void init() {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        teamScale = HudLayout.clampScale(config.teamScale);
        if (config.teamCustomPosition) {
            screenPanelX = config.teamX;
            screenPanelY = config.teamY;
        } else {
            screenPanelX = (int) Math.round((width - panelWidth * teamScale) / 2.0D);
            screenPanelY = (int) Math.round((height - panelHeight * teamScale) / 2.0D);
        }
        panelX = 0;
        panelY = 0;
        listX = 12;
        listY = 100;
        listWidth = 250;
        teamX = 280;
        teamY = 100;
        teamWidth = 268;
        teamHeight = 260;

        // Format toggle
        addRenderableWidget(Button.builder(
            Component.literal("Formato: " + format.label),
            pressed -> cycleFormat()
        ).bounds(panelX + 40, panelY + 12, 160, 20).build());

        // Page navigation
        addRenderableWidget(Button.builder(
            Component.literal("← Anterior"),
            pressed -> previousPage()
        ).bounds(panelX + 40, panelY + panelHeight - 30, 100, 20).build());

        addRenderableWidget(Button.builder(
            Component.literal("Siguiente →"),
            pressed -> nextPage()
        ).bounds(panelX + panelWidth - 160, panelY + panelHeight - 30, 100, 20).build());

        // Close button
        addRenderableWidget(Button.builder(
            Component.literal("Cerrar"),
            pressed -> onClose()
        ).bounds(panelX + panelWidth - 140, panelY + 12, 64, 20).build());

        // Refresh
        addRenderableWidget(Button.builder(
            Component.literal("Actualizar"),
            pressed -> refresh()
        ).bounds(panelX + 216, panelY + 12, 78, 20).build());
    }

    private void cycleFormat() {
        format = format == Format.SINGLES ? Format.DOUBLES : Format.SINGLES;
        page = 0;
        selectedIndex = -1;
        init(Minecraft.getInstance(), width, height);
    }

    private void nextPage() {
        int maxPage = Math.max(0, (rankedCandidates.size() - format.teamSize) / format.teamSize);
        if (page < maxPage) {
            page++;
            selectedIndex = -1;
        }
    }

    private void previousPage() {
        if (page > 0) {
            page--;
            selectedIndex = -1;
        }
    }

    private void refresh() {
        loadAllPokemon();
        rankCandidates();
        page = 0;
        selectedIndex = -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.pose().pushPose();
        graphics.pose().translate(screenPanelX, screenPanelY, 0.0D);
        graphics.pose().scale((float) teamScale, (float) teamScale, 1.0F);

        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, BG);
        drawBorder(graphics, panelX, panelY, panelWidth, panelHeight, BORDER);

        // Title sits below the top action buttons instead of underneath them.
        String title = "BATTLE ADVISOR · TEAM BUILDER · " + Math.round(teamScale * 100.0D) + "%";
        graphics.drawString(font, fit(title, panelWidth - 24), panelX + 12, panelY + 46, BORDER, false);

        // Page indicator
        int maxPage = Math.max(0, (rankedCandidates.size() - format.teamSize) / format.teamSize);
        String pageInfo = "Equipo " + (page + 1) + " de " + (maxPage + 1) + " · " + format.label;
        graphics.drawString(font, pageInfo, panelX + 180, panelY + panelHeight - 28, CYAN, false);

        // Candidate list (left)
        renderCandidateList(graphics);

        // The right column shows the team by default and temporarily becomes
        // the selected Pokémon's details, so both get the full usable width.
        if (selectedIndex < 0) {
            renderCurrentTeam(graphics);
        } else {
            renderDetails(graphics);
        }

        super.render(graphics, logicalMouseX(mouseX), logicalMouseY(mouseY), delta);
        graphics.pose().popPose();
        HudResizeHandles.draw(
            graphics, screenPanelX, screenPanelY,
            (int) Math.ceil(panelWidth * teamScale), (int) Math.ceil(panelHeight * teamScale));
    }

    private void renderCandidateList(GuiGraphics graphics) {
        int start = page * format.teamSize;
        int end = Math.min(start + format.teamSize, rankedCandidates.size());

        graphics.drawString(font, fit("EQUIPO PROPUESTO · DISPONIBLES (" + rankedCandidates.size() + ")", listWidth),
            listX, listY - 18, BORDER, false);

        for (int i = start; i < end; i++) {
            TeamAdvisorEngine.Candidate candidate = rankedCandidates.get(i);
            PokemonView pokemon = candidate.pokemon();
            int y = listY + (i - start) * 28;
            boolean selected = i == selectedIndex;

            graphics.fill(listX, y, listX + listWidth, y + 25, selected ? CARD_SELECTED : CARD);
            if (selected) {
                drawBorder(graphics, listX, y, listWidth, 25, CYAN);
            }

            int textX = listX + 4;
            ResourceLocation sprite = PokemonSpriteCache.get(pokemon.speciesId());
            if (sprite != null) {
                graphics.blit(sprite, listX + 2, y + 1, 0.0F, 0.0F, 22, 22, 22, 22);
                textX = listX + 27;
            }

            String location = pokemon.storageLocation().isEmpty() ? "" : " · " + pokemon.storageLocation();
            String rank = "#" + (i + 1) + " ";
            graphics.drawString(font, fit(rank + pokemon.name() + " Nv" + pokemon.level() + location, listX + listWidth - textX - 4),
                textX, y + 3, selected ? CYAN : TEXT, false);

            String move = candidate.bestMove() == null ? "Sin ataque" : candidate.bestMove().move().displayNameEs();
            graphics.drawString(font, fit(move + " · " + candidate.reasonEs(), listX + listWidth - textX - 4),
                textX, y + 14, candidate.bestMove() == null ? MUTED : CYAN, false);
        }
    }

    private void renderCurrentTeam(GuiGraphics graphics) {
        int start = page * format.teamSize;
        int end = Math.min(start + format.teamSize, rankedCandidates.size());
        
        graphics.drawString(font, "EQUIPO ACTUAL", teamX, teamY - 18, BORDER, false);

        if (start >= rankedCandidates.size()) {
            graphics.drawString(font, "No hay suficientes Pokémon", teamX, teamY + 10, MUTED, false);
            return;
        }

        for (int i = start; i < end; i++) {
            TeamAdvisorEngine.Candidate candidate = rankedCandidates.get(i);
            PokemonView pokemon = candidate.pokemon();
            int idx = i - start;
            int y = teamY + idx * 60;

            graphics.fill(teamX, y, teamX + teamWidth, y + 55, CARD);
            drawBorder(graphics, teamX, y, teamWidth, 55, idx == 0 ? GREEN : BORDER);

            int textX = teamX + 4;
            ResourceLocation sprite = PokemonSpriteCache.get(pokemon.speciesId());
            if (sprite != null) {
                graphics.blit(sprite, teamX + 4, y + 4, 0.0F, 0.0F, 48, 48, 48, 48);
                textX = teamX + 58;
            }

            String posLabel = format == Format.SINGLES ? "#" + (idx + 1) : (idx < 2 ? "L" + (idx + 1) : "R" + (idx - 1));
            String location = pokemon.storageLocation().isEmpty() ? "" : " · " + pokemon.storageLocation();
            graphics.drawString(font, fit(posLabel + " " + pokemon.name() + " Nv" + pokemon.level() + location, teamX + teamWidth - textX - 4), 
                textX, y + 4, idx == 0 ? GREEN : TEXT, false);

            String types = pokemon.types().stream().map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("?");
            graphics.drawString(font, types, textX, y + 20, CYAN, false);

            String move = candidate.bestMove() == null ? "Sin ataque usable" : candidate.bestMove().move().displayNameEs();
            String eff = candidate.bestMove() == null ? "" : " · " + candidate.bestMove().effectivenessLabel();
            graphics.drawString(font, fit(move + eff, teamX + teamWidth - textX - 4), 
                textX, y + 34, candidate.bestMove() == null ? MUTED : GREEN, false);

            // HP bar
            int barWidth = 100;
            int hpBarWidth = (int) (barWidth * pokemon.hpPercent());
            graphics.fill(teamX + teamWidth - barWidth - 8, y + 48, teamX + teamWidth - 8, y + 52, 0xFF333333);
            int hpColor = pokemon.hpPercent() > 0.5 ? GREEN : pokemon.hpPercent() > 0.25 ? YELLOW : RED;
            graphics.fill(teamX + teamWidth - barWidth - 8, y + 48, teamX + teamWidth - barWidth - 8 + hpBarWidth, y + 52, hpColor);
        }
    }

    private void renderDetails(GuiGraphics graphics) {
        if (selectedIndex < 0 || selectedIndex >= rankedCandidates.size()) {
            selectedIndex = -1;
            return;
        }

        int detailX = teamX;
        int detailY = teamY;
        int detailWidth = teamWidth;
        TeamAdvisorEngine.Candidate candidate = rankedCandidates.get(selectedIndex);
        PokemonView pokemon = candidate.pokemon();

        graphics.drawString(font, fit("DETALLE · CLIC EN LA LISTA PARA VOLVER", detailWidth),
            detailX, detailY - 18, BORDER, false);
        graphics.drawString(font, fit(pokemon.name(), detailWidth), detailX, detailY, CYAN, false);
        
        String types = pokemon.types().stream().map(PokemonType::getDisplayNameEs).reduce((a, b) -> a + "/" + b).orElse("?");
        String location = pokemon.storageLocation().isEmpty() ? "" : " · " + pokemon.storageLocation();
        graphics.drawString(font, fit("Nv" + pokemon.level() + " · " + types + location, detailWidth), detailX, detailY + 14, MUTED, false);

        // Stats
        graphics.drawString(font, "STATS", detailX, detailY + 32, BORDER, false);
        Map<String, Integer> stats = pokemon.baseStats();
        String[] statNames = {"PS", "ATK", "DEF", "SPA", "SPD", "SPE"};
        String[] statKeys = {"hp", "atk", "def", "spa", "spd", "spe"};
        int statY = detailY + 44;
        for (int i = 0; i < statNames.length; i++) {
            int base = stats.getOrDefault(statKeys[i], 0);
            int actual = getActualStat(pokemon, statKeys[i]);
            graphics.drawString(font, statNames[i] + ": " + base + " (" + actual + ")", detailX, statY, TEXT, false);
            statY += 12;
        }

        // Moves
        graphics.drawString(font, "MOVIMIENTOS", detailX, statY + 4, BORDER, false);
        int moveY = statY + 16;
        for (TeamAdvisorEngine.MoveAnalysisView move : candidate.moves()) {
            if (moveY > panelY + panelHeight - 40) break;
            boolean best = move == candidate.bestMove();
            String advice;
            int color;
            if (!move.move().isDamaging()) {
                advice = "APOYO"; color = CYAN;
            } else if (move.effectiveness() <= 0.0D) {
                advice = "NO USAR"; color = MUTED;
            } else if (best) {
                advice = "MEJOR"; color = GREEN;
            } else if (move.effectiveness() < 1.0D) {
                advice = "EVITA"; color = RED;
            } else {
                advice = "OPCIÓN"; color = TEXT;
            }
            graphics.drawString(font, fit(move.move().displayNameEs() + " · " + advice, detailWidth), detailX, moveY, color, false);
            if (move.move().isDamaging()) {
                graphics.drawString(font, move.effectivenessLabel() + " · " + move.minDamage() + "-" + move.maxDamage(), detailX, moveY + 10, color == RED ? MUTED : color, false);
            }
            moveY += 22;
        }
    }

    private int getActualStat(PokemonView pokemon, String statKey) {
        return switch (statKey) {
            case "hp" -> pokemon.maxHp();
            case "atk" -> pokemon.attack();
            case "def" -> pokemon.defence();
            case "spa" -> pokemon.specialAttack();
            case "spd" -> pokemon.specialDefence();
            case "spe" -> pokemon.speed();
            default -> 0;
        };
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
            if (logicalY < 42) {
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

        // Click on the current page's candidate list. Clicking the selected
        // card again returns from details to the proposed team.
        int start = page * format.teamSize;
        int end = Math.min(start + format.teamSize, rankedCandidates.size());
        if (logicalX >= listX && logicalX < listX + listWidth && logicalY >= listY) {
            int index = start + (logicalY - listY) / 28;
            if (index >= start && index < end) {
                selectedIndex = selectedIndex == index ? -1 : index;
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
        if (logicalY < 30 || logicalX >= teamX) {
            return adjustScale(vertical * 0.05D);
        }
        return false;
    }

    public boolean adjustScale(double delta) {
        BattleAdvisorConfig config = BattleAdvisorConfig.get();
        double scale = HudLayout.clampScale(teamScale + delta);
        if (Double.compare(scale, teamScale) == 0) {
            return true;
        }
        HudLayout.ScaledLayout layout = HudLayout.scaleAroundCenter(
            screenPanelX, screenPanelY,
            (int) Math.ceil(panelWidth * teamScale), (int) Math.ceil(panelHeight * teamScale),
            panelWidth, panelHeight, scale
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

    private String fit(String text, int maxWidth) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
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