package com.jackkai.battleadvisor;

import com.cobblemon.mod.common.api.abilities.PotentialAbility;
import com.cobblemon.mod.common.api.moves.Move;
import com.cobblemon.mod.common.api.pokemon.stats.Stat;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.client.CobblemonClient;
import com.cobblemon.mod.common.client.battle.ActiveClientBattlePokemon;
import com.cobblemon.mod.common.client.battle.ClientBattle;
import com.cobblemon.mod.common.client.battle.ClientBattleActor;
import com.cobblemon.mod.common.client.battle.ClientBattlePokemon;
import com.cobblemon.mod.common.client.battle.ClientBattleSide;
import com.cobblemon.mod.common.client.battle.SingleActionRequest;
import com.cobblemon.mod.common.client.storage.ClientBox;
import com.cobblemon.mod.common.client.storage.ClientPC;
import com.cobblemon.mod.common.client.storage.ClientParty;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import kotlin.Unit;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Polls Cobblemon's client battle mirror and turns it into the small,
 * Minecraft-free snapshot consumed by the engine and the HUD.
 */
public final class BattleStateTracker {
    public static final BattleStateTracker INSTANCE = new BattleStateTracker();
    private static final Logger LOGGER = Logger.getLogger(BattleStateTracker.class.getName());

    private static final String[] OPPONENT_MARKERS = {
        "enemigo", "enemiga", "opposing", "the opposing", "rival", "salvaje", "wild"
    };

    private volatile boolean hudEnabled = true;
    private volatile BattleSnapshot snapshot;
    private volatile DamageAndMatchupEngine.BattleAnalysis analysis;
    private volatile BattleConditions conditions = BattleConditions.clear();
    private volatile OpponentMemory memory = new OpponentMemory();
    private volatile String currentOpponentKey = "";
    private volatile String currentOpponentName = "";
    private volatile int opponentTargetIndex;
    private volatile int opponentTargetCount = 1;
    private volatile String playerName = "";
    private volatile String lastPlayerMoveId = "";

    // Battle streak tracking
    private volatile int currentStreak = 0;
    private volatile boolean inTowerBattle = false;

    private ClientBattle activeBattle;
    private UUID activeBattleId;
    private int tickCounter;
    private int turnCounter;
    private int weatherExpiresAt;
    private int playerReflectExpiresAt;
    private int playerLightScreenExpiresAt;
    private int opponentReflectExpiresAt;
    private int opponentLightScreenExpiresAt;
    private int playerTailwindExpiresAt;
    private int opponentTailwindExpiresAt;
    private int trickRoomExpiresAt;
    private int terrainExpiresAt;
    private kotlin.jvm.functions.Function1<FormattedCharSequence, Unit> messageListener;
    private String lastLogLine = "";
    private long lastLogLineAt;
    private UUID lastActivePlayerUuid;
    private UUID battlePlayerPokemonUuid;

    private BattleStateTracker() {
    }

    public void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> onClientTick());
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (activeBattle != null && message != null) {
                onLogLine(message.getString());
            }
        });
    }

    public boolean isHudEnabled() {
        return hudEnabled;
    }

    public void setHudEnabled(boolean enabled) {
        hudEnabled = enabled;
    }

    public void toggleHud() {
        hudEnabled = !hudEnabled;
    }

    public boolean hasBattle() {
        return CobblemonClient.INSTANCE.getBattle() != null;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public boolean isInTowerBattle() {
        return inTowerBattle;
    }

    public BattleSnapshot getSnapshot() {
        return snapshot;
    }

    public DamageAndMatchupEngine.BattleAnalysis getAnalysis() {
        return analysis;
    }

    public BattleConditions getConditions() {
        return conditions;
    }

    public int getOpponentTargetIndex() {
        return opponentTargetIndex;
    }

    public int getOpponentTargetCount() {
        return opponentTargetCount;
    }

    /** Cycles the enemy evaluated in doubles/multi battles. */
    public void cycleOpponentTarget() {
        if (opponentTargetCount > 1) {
            opponentTargetIndex = (opponentTargetIndex + 1) % opponentTargetCount;
        }
    }

    public OpponentMemory getMemory() {
        return memory;
    }

    private void onClientTick() {
        ClientBattle battle = CobblemonClient.INSTANCE.getBattle();
        if (battle == null) {
            if (activeBattle != null) {
                reset();
            }
            return;
        }

        if (battle != activeBattle || !battle.getBattleId().equals(activeBattleId)) {
            startBattle(battle);
        }

        tickCounter++;
        if (tickCounter % 2 == 0) {
            rebuild(battle);
        }
    }

    private void startBattle(ClientBattle battle) {
        detachMessageListener();

        activeBattle = battle;
        activeBattleId = battle.getBattleId();
        memory = new OpponentMemory();
        conditions = BattleConditions.clear();
        currentOpponentKey = "";
        currentOpponentName = "";
        snapshot = null;
        analysis = null;
        tickCounter = 0;
        turnCounter = 0;
        opponentTargetIndex = 0;
        opponentTargetCount = 1;
        lastLogLine = "";
        lastLogLineAt = 0L;
        lastPlayerMoveId = "";
        lastActivePlayerUuid = null;
        battlePlayerPokemonUuid = null;
        clearFieldExpiries();
        playerName = Minecraft.getInstance().player == null
            ? ""
            : Minecraft.getInstance().player.getGameProfile().getName();

        // Pick up the current language and every move known by Cobblemon. This
        // is the fallback for moves that the local dictionary does not contain.
        MoveResolver.refresh();
        AbilityDatabase.refresh();

        try {
            messageListener = sequence -> {
                onLogLine(sequenceToString(sequence));
                return Unit.INSTANCE;
            };
            battle.getMessages().subscribe(messageListener);
        } catch (Exception exception) {
            LOGGER.log(Level.WARNING, "Could not subscribe to Cobblemon battle messages", exception);
        }
    }

    private void detachMessageListener() {
        if (messageListener != null && activeBattle != null) {
            try {
                activeBattle.getMessages().getListeners().remove(messageListener);
            } catch (Exception exception) {
                LOGGER.log(Level.FINE, "Could not detach Cobblemon battle listener", exception);
            }
        }
        messageListener = null;
    }

    private void reset() {
        LearningStore.getInstance().save();
        detachMessageListener();
        activeBattle = null;
        activeBattleId = null;
        snapshot = null;
        analysis = null;
        memory = new OpponentMemory();
        conditions = BattleConditions.clear();
        currentOpponentKey = "";
        currentOpponentName = "";
        tickCounter = 0;
        turnCounter = 0;
        opponentTargetIndex = 0;
        opponentTargetCount = 1;
        lastLogLine = "";
        lastLogLineAt = 0L;
        lastPlayerMoveId = "";
        lastActivePlayerUuid = null;
        battlePlayerPokemonUuid = null;
        clearFieldExpiries();
    }

    private void rebuild(ClientBattle battle) {
        try {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null) {
                snapshot = null;
                analysis = null;
                return;
            }

            UUID playerId = client.player.getUUID();
            ClientBattleActor playerActor = battle.getParticipatingActor(playerId);
            if (playerActor == null) {
                snapshot = null;
                analysis = null;
                return;
            }

            ActiveClientBattlePokemon playerSlot = firstActive(playerActor);
            List<ActiveClientBattlePokemon> opponentSlots = findOpponentSlots(battle, playerActor);
            if (playerSlot == null || opponentSlots.isEmpty()) {
                snapshot = null;
                analysis = null;
                return;
            }
            opponentTargetCount = opponentSlots.size();
            opponentTargetIndex = Math.max(0, Math.min(opponentTargetIndex, opponentSlots.size() - 1));
            ActiveClientBattlePokemon opponentSlot = opponentSlots.get(opponentTargetIndex);
            if (playerSlot.getBattlePokemon() == null || opponentSlot.getBattlePokemon() == null) {
                snapshot = null;
                analysis = null;
                return;
            }

            ClientBattlePokemon playerBattlePokemon = playerSlot.getBattlePokemon();
            battlePlayerPokemonUuid = playerBattlePokemon.getUuid();
            ClientBattlePokemon opponentBattlePokemon = opponentSlot.getBattlePokemon();
            Pokemon activePartyPokemon = findActivePartyPokemon(playerBattlePokemon);
            PokemonCompetitiveData opponentSet = findOpponentSet(opponentBattlePokemon);

            PokemonView playerView = activePartyPokemon != null
                ? buildPartyView(activePartyPokemon, playerBattlePokemon, true)
                : buildPlayerFallbackView(playerBattlePokemon);
            PokemonView opponentView = buildOpponentView(opponentBattlePokemon, opponentSet);

            String nextOpponentKey = TextUtils.normalize(opponentView.speciesId());
            if (!currentOpponentKey.isEmpty() && !currentOpponentKey.equals(nextOpponentKey)) {
                LearningStore.getInstance().recordSwitch(currentOpponentKey, nextOpponentKey);
            }
            currentOpponentKey = nextOpponentKey;
            currentOpponentName = opponentView.name();

            // Choice items lock the holder into the first move it uses. The
            // lock clears when the active Pokémon changes or the item is lost.
            UUID activePlayerUuid = activePartyPokemon != null
                ? activePartyPokemon.getUuid()
                : playerBattlePokemon.getUuid();
            String lockedMoveId = "";
            if (ItemDatabase.isChoiceItem(playerView.itemId())) {
                if (lastActivePlayerUuid != null && !lastActivePlayerUuid.equals(activePlayerUuid)) {
                    lastPlayerMoveId = "";
                }
                lastActivePlayerUuid = activePlayerUuid;
                lockedMoveId = lastPlayerMoveId;
            } else {
                lastPlayerMoveId = "";
                lastActivePlayerUuid = activePlayerUuid;
            }

            List<PokemonView> bench = buildBench(playerBattlePokemon, activePartyPokemon, playerActor);
            ClientBattleActor opponentActor = opponentBattlePokemon.getActor() == null
                ? findOpponentActor(battle, playerActor)
                : opponentBattlePokemon.getActor();
            List<PokemonView> opponentBench = buildOpponentBench(opponentActor, opponentBattlePokemon);
            BattleSnapshot newSnapshot = new BattleSnapshot(
                playerView,
                bench,
                opponentView,
                memory,
                conditions,
                Math.max(0, turnCounter),
                System.currentTimeMillis(),
                lockedMoveId,
                isSwitchAllowed(battle, playerActor, activePlayerUuid),
                opponentBench
            );
            snapshot = newSnapshot;
            analysis = DamageAndMatchupEngine.analyze(newSnapshot, opponentSet);
        } catch (Exception exception) {
            LOGGER.log(Level.WARNING, "Could not rebuild Battle Advisor snapshot", exception);
            snapshot = null;
            analysis = null;
        }
    }

    /** Living party Pokémon for the Team Lab. */
    public List<PokemonView> getPartyViews() {
        List<PokemonView> result = new ArrayList<>();
        int slot = 0;
        for (Pokemon pokemon : myParty()) {
            slot++;
            if (pokemon != null && pokemon.getCurrentHealth() > 0) {
                result.add(buildPartyView(pokemon, null, true, "E" + slot));
            }
        }
        return result;
    }

    /**
     * Living Pokémon in every locally synchronized PC box. Cobblemon only sends
     * PC contents after the player opens the PC, so an empty result is expected
     * before the first synchronization.
     */
    public List<PokemonView> getPcViews() {
        List<PokemonView> result = new ArrayList<>();
        for (ClientPC pc : CobblemonClient.INSTANCE.getStorage().getPcStores().values()) {
            if (pc == null) {
                continue;
            }
            int boxNumber = 0;
            for (ClientBox box : pc.getBoxes()) {
                boxNumber++;
                if (box == null) {
                    continue;
                }
                List<Pokemon> slots = box.getSlots();
                for (int slot = 0; slot < slots.size(); slot++) {
                    Pokemon pokemon = slots.get(slot);
                    if (pokemon != null && pokemon.getCurrentHealth() > 0) {
                        // Compact and unambiguous: C3-H12 = box 3, slot 12.
                        result.add(buildPartyView(pokemon, null, true, "C" + boxNumber + "-H" + (slot + 1)));
                    }
                }
            }
        }
        return result;
    }

    private PokemonView buildPartyView(Pokemon pokemon, ClientBattlePokemon battlePokemon, boolean playerSide) {
        return buildPartyView(pokemon, battlePokemon, playerSide, "");
    }

    private PokemonView buildPartyView(Pokemon pokemon, ClientBattlePokemon battlePokemon, boolean playerSide, String storageLocation) {
        ItemStack held = pokemon.heldItem();
        String itemId = held.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
        String itemName = held.isEmpty() ? "" : held.getHoverName().getString();
        FormData form = pokemon.getForm();

        return PokemonView.builder()
            .name(partyDisplayName(pokemon))
            .speciesId(pokemon.getSpecies().getResourceIdentifier().getPath())
            .form(battlePokemon != null ? formOf(battlePokemon) : form.getName())
            .types(typesOf(form))
            .level(pokemon.getLevel())
            .currentHp(pokemon.getCurrentHealth())
            .maxHp(pokemon.getMaxHealth())
            .attack(pokemon.getAttack())
            .defence(pokemon.getDefence())
            .specialAttack(pokemon.getSpecialAttack())
            .specialDefence(pokemon.getSpecialDefence())
            .speed(pokemon.getSpeed())
            .boosts(battlePokemon != null ? boostsOf(battlePokemon) : Map.of())
            .status(battlePokemon != null ? statusOf(battlePokemon) : partyStatusOf(pokemon))
            .itemId(itemId)
            .itemName(itemName)
            .ability(pokemon.getAbility().getName())
            .moves(movesOf(pokemon))
            .playerSide(playerSide)
            .baseStats(baseStatsOf(form))
            .ivs(ivsOf(pokemon))
            .evs(evsOf(pokemon))
            .nature(pokemon.getNature().getName().getPath())
            .storageLocation(storageLocation)
            .build();
    }

    private static Map<String, Integer> ivsOf(Pokemon pokemon) {
        Map<String, Integer> ivs = new LinkedHashMap<>();
        try {
            ivs.put("hp", pokemon.getIvs().get(Stats.HP));
            ivs.put("atk", pokemon.getIvs().get(Stats.ATTACK));
            ivs.put("def", pokemon.getIvs().get(Stats.DEFENCE));
            ivs.put("spa", pokemon.getIvs().get(Stats.SPECIAL_ATTACK));
            ivs.put("spd", pokemon.getIvs().get(Stats.SPECIAL_DEFENCE));
            ivs.put("spe", pokemon.getIvs().get(Stats.SPEED));
        } catch (Exception e) {
            // Fallback to perfect IVs if not available
            ivs.put("hp", 31); ivs.put("atk", 31); ivs.put("def", 31);
            ivs.put("spa", 31); ivs.put("spd", 31); ivs.put("spe", 31);
        }
        return ivs;
    }

    private static Map<String, Integer> evsOf(Pokemon pokemon) {
        Map<String, Integer> evs = new LinkedHashMap<>();
        try {
            evs.put("hp", pokemon.getEvs().get(Stats.HP));
            evs.put("atk", pokemon.getEvs().get(Stats.ATTACK));
            evs.put("def", pokemon.getEvs().get(Stats.DEFENCE));
            evs.put("spa", pokemon.getEvs().get(Stats.SPECIAL_ATTACK));
            evs.put("spd", pokemon.getEvs().get(Stats.SPECIAL_DEFENCE));
            evs.put("spe", pokemon.getEvs().get(Stats.SPEED));
        } catch (Exception e) {
            // Fallback to zero EVs if not available
            evs.put("hp", 0); evs.put("atk", 0); evs.put("def", 0);
            evs.put("spa", 0); evs.put("spd", 0); evs.put("spe", 0);
        }
        return evs;
    }

    private PokemonView buildPlayerFallbackView(ClientBattlePokemon battlePokemon) {
        List<PokemonType> types = typesOf(battlePokemon.getSpecies());
        Map<String, Integer> baseStats = baseStatsOf(battlePokemon.getSpecies());
        int maxHp = hpMaxOf(battlePokemon);
        int currentHp = hpCurrentOf(battlePokemon);
        int level = battlePokemon.getLevel() > 0 ? battlePokemon.getLevel() : 100;
        List<MoveData> knownMoves = List.of();
        BattleSnapshot previous = snapshot;
        if (previous != null && previous.playerActive() != null
            && previous.playerActive().speciesId().equals(battlePokemon.getSpecies().getResourceIdentifier().getPath())) {
            // Keep the HUD useful for the few ticks in which the battle slot
            // has changed but the party mirror has not caught up yet.
            knownMoves = previous.playerActive().moves();
        }
        return PokemonView.builder()
            .name(battlePokemon.getDisplayName().getString())
            .speciesId(battlePokemon.getSpecies().getResourceIdentifier().getPath())
            .form(formOf(battlePokemon))
            .types(types)
            .level(level)
            .currentHp(currentHp)
            .maxHp(maxHp)
            .attack(statBase(baseStats, "atk", level))
            .defence(statBase(baseStats, "def", level))
            .specialAttack(statBase(baseStats, "spa", level))
            .specialDefence(statBase(baseStats, "spd", level))
            .speed(statBase(baseStats, "spe", level))
            .boosts(boostsOf(battlePokemon))
            .status(statusOf(battlePokemon))
            .moves(knownMoves)
            .playerSide(true)
            .baseStats(baseStats)
            .build();
    }

    private PokemonView buildOpponentView(ClientBattlePokemon battlePokemon, PokemonCompetitiveData competitive) {
        PokemonCompetitiveData set = competitive;
        boolean knownSet = competitive != null;
        FormData form = battleFormOf(battlePokemon);
        List<PokemonType> types = set != null ? set.getTypeList() : typesOf(form);
        Map<String, Integer> baseStats = set != null ? set.baseStats : baseStatsOf(form);
        String inferredAbility = set != null ? set.ability : firstAbilityOf(form);
        String speciesId = battlePokemon.getSpecies().getResourceIdentifier().getPath();
        int level = battlePokemon.getLevel() > 0 ? battlePokemon.getLevel() : (set == null ? 100 : set.level);

        Map<String, Integer> stats;
        if (set != null) {
            // Diosesmon's badges raise the level cap gradually. Recompute the
            // spread at the opponent's current level instead of using Nv100.
            stats = set.getStatsAtLevel(level);
        } else {
            PokemonView provisional = PokemonView.builder()
                .name(battlePokemon.getDisplayName().getString())
                .speciesId(speciesId)
                .types(types)
                .level(level)
                .currentHp(1)
                .maxHp(1)
                .ability(inferredAbility)
                .baseStats(baseStats)
                .build();
            set = PokemonCompetitiveData.fallbackFor(provisional);
            stats = set.getStatsAtLevel(level);
        }

        // Opponents normally expose HP as a 0..1 ratio, with maxHp=1. Using
        // that sentinel as real HP produced absurd 999%+ rolls. Estimate max
        // HP from species/level/EVs and apply the visible ratio to it.
        int maxHp = battlePokemon.isHpFlat()
            ? hpMaxOf(battlePokemon)
            : Math.max(1, stats.getOrDefault("hp", hpMaxOf(battlePokemon)));
        int currentHp = battlePokemon.isHpFlat()
            ? hpCurrentOf(battlePokemon)
            : hpFromRatio(battlePokemon.getHpValue(), maxHp);

        String itemId = memory.getItem(speciesId);
        if (TextUtils.nullOrBlank(itemId)) {
            itemId = set.item;
        }
        String ability = TextUtils.defaultIfBlank(
            memory.getAbility(speciesId),
            TextUtils.defaultIfBlank(set.ability, inferredAbility)
        );
        List<MoveData> moves = new ArrayList<>(set.getMoveList());
        for (String revealed : memory.getMoves(speciesId)) {
            MoveData resolved = MoveResolver.resolve(revealed);
            if (resolved != null) {
                if (resolved.hasPpData()) {
                    int uses = memory.getMoveUses(speciesId, resolved.id());
                    resolved = resolved.withPp(Math.max(0, resolved.maxPp() - uses), resolved.maxPp());
                }
                String resolvedId = resolved.id();
                if (moves.stream().noneMatch(existing -> existing.id().equals(resolvedId))) {
                    moves.add(resolved);
                }
            }
        }
        if (moves.isEmpty()) {
            // Unknown species: assume one STAB move per type so the OHKO risk
            // and switch scoring are not blind. The HUD shows "SET ?" and the
            // moves are marked as estimates.
            boolean physical = stats.getOrDefault("atk", 1) >= stats.getOrDefault("spa", 1);
            MoveData.Category category = physical ? MoveData.Category.PHYSICAL : MoveData.Category.SPECIAL;
            for (PokemonType type : types) {
                if (type != null) {
                    moves.add(MoveData.assumed(
                        "assumed-" + type.getId(),
                        "STAB " + type.getDisplayNameEs(),
                        type,
                        category
                    ));
                }
            }
        }

        return PokemonView.builder()
            .name(battlePokemon.getDisplayName().getString())
            .speciesId(speciesId)
            .form(formOf(battlePokemon))
            .types(types)
            .level(level)
            .currentHp(currentHp)
            .maxHp(maxHp)
            .attack(stats.getOrDefault("atk", 1))
            .defence(stats.getOrDefault("def", 1))
            .specialAttack(stats.getOrDefault("spa", 1))
            .specialDefence(stats.getOrDefault("spd", 1))
            .speed(stats.getOrDefault("spe", 1))
            .boosts(boostsOf(battlePokemon))
            .status(statusOf(battlePokemon))
            .itemId(itemId)
            .itemName(ItemDatabase.display(itemId))
            .ability(ability)
            .moves(moves)
            .playerSide(false)
            .baseStats(baseStats)
            .setKnown(knownSet)
            .build();
    }

    private List<PokemonView> buildBench(ClientBattlePokemon activeBattlePokemon, Pokemon activePartyPokemon, ClientBattleActor playerActor) {
        List<PokemonView> bench = new ArrayList<>();
        UUID activePartyUuid = activePartyPokemon == null ? null : activePartyPokemon.getUuid();
        String activeSpecies = activeBattlePokemon.getSpecies().getResourceIdentifier().getPath();
        String activeName = TextUtils.normalize(activeBattlePokemon.getDisplayName().getString());

        // Use the actual battle party (playerActor.getPokemon()) which respects
        // format restrictions like Battle Tower 3v3. Falls back to storage party.
        Iterable<Pokemon> battleParty = getBattleParty(playerActor);

        int slot = 0;
        for (Pokemon pokemon : battleParty) {
            slot++;
            if (pokemon == null || pokemon.getCurrentHealth() <= 0) {
                continue;
            }
            if (activePartyUuid != null) {
                if (pokemon.getUuid().equals(activePartyUuid)) {
                    continue;
                }
            } else if (pokemon.getUuid().equals(activeBattlePokemon.getUuid())) {
                continue;
            } else if (pokemon.getSpecies().getResourceIdentifier().getPath().equals(activeSpecies)
                && TextUtils.normalize(partyDisplayName(pokemon)).equals(activeName)) {
                continue;
            }
            bench.add(buildPartyView(pokemon, null, true, "E" + slot));
        }
        return bench;
    }

    /**
     * Returns the Pokémon actually brought into battle (respects format limits
     * like Battle Tower 3v3, VGC 4v4, etc.). Falls back to storage party if
     * the battle actor is not available.
     */
    private Iterable<Pokemon> getBattleParty(ClientBattleActor playerActor) {
        if (playerActor != null && playerActor.getPokemon() != null) {
            return playerActor.getPokemon();
        }
        return myParty();
    }

    /** Opponent roster that Cobblemon has legitimately synchronized to the client. */
    private List<PokemonView> buildOpponentBench(ClientBattleActor opponentActor, ClientBattlePokemon active) {
        if (opponentActor == null || opponentActor.getPokemon() == null) {
            return List.of();
        }
        List<PokemonView> result = new ArrayList<>();
        for (Pokemon pokemon : opponentActor.getPokemon()) {
            if (pokemon == null || pokemon.getCurrentHealth() <= 0) {
                continue;
            }
            if (active != null && pokemon.getUuid().equals(active.getUuid())) {
                continue;
            }
            result.add(buildPartyView(pokemon, null, false));
        }
        return result;
    }

    /** Raids/1v1 and trapping effects must never produce a switch suggestion. */
    private boolean isSwitchAllowed(ClientBattle battle, ClientBattleActor playerActor, UUID activeUuid) {
        if (playerActor.getPokemon() != null && playerActor.getPokemon().size() <= 1) {
            return false;
        }
        String rules = TextUtils.normalize(battle.getBattleFormat().getRuleSet().toString());
        if (rules.contains("raid") || rules.contains("noswitch") || rules.contains("switchdisabled")) {
            return false;
        }
        for (SingleActionRequest request : battle.getPendingActionRequests()) {
            if (request == null || request.getActivePokemon() == null || request.getMoveSet() == null) {
                continue;
            }
            ClientBattlePokemon requested = request.getActivePokemon().getBattlePokemon();
            if (requested != null && requested.getUuid().equals(activeUuid) && request.getMoveSet().getTrapped()) {
                return false;
            }
        }
        return true;
    }

    /** Every enemy active slot, ordered so G/right-click can select a target. */
    private List<ActiveClientBattlePokemon> findOpponentSlots(ClientBattle battle, ClientBattleActor playerActor) {
        List<ActiveClientBattlePokemon> result = new ArrayList<>();
        ClientBattleSide playerSide = playerActor.getSide();
        for (ClientBattleSide side : battle.getSides()) {
            if (side == playerSide) {
                continue;
            }
            for (ClientBattleActor actor : side.getActors()) {
                if (actor == null) {
                    continue;
                }
                for (ActiveClientBattlePokemon active : actor.getActivePokemon()) {
                    if (active != null && active.getBattlePokemon() != null) {
                        result.add(active);
                    }
                }
            }
        }
        return result;
    }

    private ClientBattleActor findOpponentActor(ClientBattle battle, ClientBattleActor playerActor) {
        ClientBattleSide playerSide = playerActor.getSide();
        for (ClientBattleSide side : battle.getSides()) {
            if (side == playerSide) {
                continue;
            }
            for (ClientBattleActor actor : side.getActors()) {
                if (firstActive(actor) != null) {
                    return actor;
                }
            }
        }
        return null;
    }

    private ActiveClientBattlePokemon firstActive(ClientBattleActor actor) {
        for (ActiveClientBattlePokemon active : actor.getActivePokemon()) {
            if (active != null && active.getBattlePokemon() != null) {
                return active;
            }
        }
        return null;
    }

    private Pokemon findPartyPokemon(UUID uuid) {
        for (Pokemon pokemon : myParty()) {
            if (pokemon != null && pokemon.getUuid().equals(uuid)) {
                return pokemon;
            }
        }
        return null;
    }

    /**
     * Resolves the active party member even while Cobblemon is replacing its
     * battle-side UUID during a switch or a faint. UUID is preferred; species
     * plus display name is the fallback, with species-only as a last resort.
     */
    private Pokemon findActivePartyPokemon(ClientBattlePokemon battlePokemon) {
        Pokemon exact = findPartyPokemon(battlePokemon.getUuid());
        if (exact != null) {
            return exact;
        }
        String species = battlePokemon.getSpecies().getResourceIdentifier().getPath();
        String displayName = TextUtils.normalize(battlePokemon.getDisplayName().getString());
        Pokemon speciesMatch = null;
        for (Pokemon pokemon : myParty()) {
            if (pokemon == null || !pokemon.getSpecies().getResourceIdentifier().getPath().equals(species)) {
                continue;
            }
            if (TextUtils.normalize(partyDisplayName(pokemon)).equals(displayName)) {
                return pokemon;
            }
            if (speciesMatch == null) {
                speciesMatch = pokemon;
            }
        }
        return speciesMatch;
    }

    /**
     * Cobblemon 1.6 called the local party getMyParty(); 1.7+ renamed it to
     * getParty(). Both versions expose the same partyStores map, so using it
     * keeps one jar compatible with both API generations without reflection.
     */
    private Iterable<Pokemon> myParty() {
        Map<UUID, ClientParty> parties = CobblemonClient.INSTANCE.getStorage().getPartyStores();
        if (parties == null || parties.isEmpty()) {
            return List.of();
        }
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            ClientParty own = parties.get(client.player.getUUID());
            if (own != null) {
                return own;
            }
        }
        if (battlePlayerPokemonUuid != null) {
            for (ClientParty party : parties.values()) {
                for (Pokemon pokemon : party) {
                    if (pokemon != null && battlePlayerPokemonUuid.equals(pokemon.getUuid())) {
                        return party;
                    }
                }
            }
        }
        return parties.size() == 1 ? parties.values().iterator().next() : List.of();
    }

    /** Nickname when present, localized species name otherwise (1.6-1.8 safe). */
    private String partyDisplayName(Pokemon pokemon) {
        if (pokemon.getNickname() != null) {
            return pokemon.getNickname().getString();
        }
        return pokemon.getSpecies().getTranslatedName().getString();
    }

    private PokemonCompetitiveData findOpponentSet(ClientBattlePokemon battlePokemon) {
        String species = battlePokemon.getSpecies().getResourceIdentifier().getPath();
        String form = formOf(battlePokemon);
        PokemonCompetitiveData set = PokemonCompetitiveData.find(species, form);
        if (set == null) {
            set = PokemonCompetitiveData.find(species, null);
        }
        // Mega Showdown does not always expose the same form string as the
        // curated data. An exact localized display-name alias ("Mega …") is a
        // safe fallback and, unlike a nickname, must match a registered name.
        String displayName = battlePokemon.getDisplayName().getString();
        PokemonCompetitiveData namedSet = PokemonCompetitiveData.find(displayName, null);
        if (namedSet != null && TextUtils.normalize(namedSet.displayName).equals(TextUtils.normalize(displayName))) {
            set = namedSet;
        }
        return set;
    }

    private List<MoveData> movesOf(Pokemon pokemon) {
        List<MoveData> moves = new ArrayList<>();
        for (Move move : pokemon.getMoveSet().getMoves()) {
            if (move != null) {
                moves.add(toMoveData(move));
            }
        }
        return moves;
    }

    private MoveData toMoveData(Move move) {
        String id = move.getName();
        MoveData known = MoveDatabase.get(id);
        PokemonType type = PokemonType.fromId(move.getType().getName());
        if (type == null) {
            type = known == null ? PokemonType.NORMAL : known.type();
        }
        MoveData.Category category = MoveData.Category.fromId(move.getDamageCategory().getName());
        if (known != null && known.category() == MoveData.Category.STATUS && category != MoveData.Category.STATUS) {
            category = known.category();
        }
        int power = (int) Math.round(move.getPower());
        if (power <= 0 && known != null) {
            power = known.power();
        }
        int accuracy = (int) Math.round(move.getAccuracy());
        if (accuracy < 0 && known != null) {
            accuracy = known.accuracy();
        }
        String displayName = move.getDisplayName().getString();
        String displayNameEs = known == null ? displayName : known.displayNameEs();
        List<String> aliases = known == null ? List.of(displayName) : known.aliases();
        return new MoveData(
            id,
            displayName,
            displayNameEs,
            type,
            category,
            power,
            accuracy,
            move.getTemplate().getPriority(),
            aliases
        ).withPp(move.getCurrentPp(), move.getMaxPp());
    }

    private List<PokemonType> typesOf(FormData form) {
        List<PokemonType> types = new ArrayList<>();
        if (form != null) {
            for (ElementalType type : form.getTypes()) {
                PokemonType parsed = PokemonType.fromId(type.getName());
                if (parsed != null) {
                    types.add(parsed);
                }
            }
        }
        return types;
    }

    private List<PokemonType> typesOf(Species species) {
        return typesOf(species.getStandardForm());
    }

    private FormData battleFormOf(ClientBattlePokemon battlePokemon) {
        Species species = battlePokemon.getSpecies();
        String formName = TextUtils.normalize(formOf(battlePokemon));
        if (!formName.isEmpty()) {
            for (FormData form : species.getForms()) {
                if (form != null && TextUtils.normalize(form.getName()).equals(formName)) {
                    return form;
                }
            }
        }
        return species.getStandardForm();
    }

    /** First legal ability for the species/form (Tynamo -> Levitate, etc.). */
    private String firstAbilityOf(FormData form) {
        if (form == null || form.getAbilities() == null) {
            return "";
        }
        for (PotentialAbility potential : form.getAbilities()) {
            if (potential != null && potential.getTemplate() != null) {
                return potential.getTemplate().getName();
            }
        }
        return "";
    }

    private static int hpFromRatio(float ratio, int maxHp) {
        if (Float.isNaN(ratio) || Float.isInfinite(ratio)) {
            return maxHp;
        }
        double clamped = Math.max(0.0D, Math.min(1.0D, ratio));
        return Math.max(0, (int) Math.round(clamped * Math.max(1, maxHp)));
    }

    private Map<String, Integer> baseStatsOf(Species species) {
        return baseStatsOf(species.getStandardForm());
    }

    private Map<String, Integer> baseStatsOf(FormData form) {
        Map<String, Integer> base = new LinkedHashMap<>();
        Map<Stat, Integer> source = form == null ? null : form.getBaseStats();
        if (source == null) {
            return base;
        }
        for (Map.Entry<Stat, Integer> entry : source.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                base.put(PokemonCompetitiveData.normalizeStatKey(entry.getKey().getShowdownId()), entry.getValue());
            }
        }
        return base;
    }

    private Map<String, Integer> boostsOf(ClientBattlePokemon battlePokemon) {
        Map<String, Integer> boosts = new LinkedHashMap<>();
        for (Map.Entry<Stat, Integer> entry : battlePokemon.getStatChanges().entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                boosts.put(PokemonCompetitiveData.normalizeStatKey(entry.getKey().getShowdownId()), entry.getValue());
            }
        }
        return boosts;
    }

    private String statusOf(ClientBattlePokemon battlePokemon) {
        if (battlePokemon.getStatus() == null) {
            return "";
        }
        return battlePokemon.getStatus().getShowdownName();
    }

    private String partyStatusOf(Pokemon pokemon) {
        if (pokemon.getStatus() == null || pokemon.getStatus().getStatus() == null) {
            return "";
        }
        return pokemon.getStatus().getStatus().getShowdownName();
    }

    private String formOf(ClientBattlePokemon battlePokemon) {
        if (battlePokemon == null || battlePokemon.getProperties() == null) {
            return "";
        }
        return TextUtils.defaultIfBlank(battlePokemon.getProperties().getForm(), "");
    }

    private int hpMaxOf(ClientBattlePokemon battlePokemon) {
        int max = (int) Math.round(battlePokemon.getMaxHp());
        return max > 0 ? max : 1;
    }

    private int hpCurrentOf(ClientBattlePokemon battlePokemon) {
        float value = battlePokemon.getHpValue();
        if (battlePokemon.isHpFlat()) {
            return Math.max(0, (int) Math.round(value));
        }
        return Math.max(0, (int) Math.round(value * hpMaxOf(battlePokemon)));
    }

    private static int statBase(Map<String, Integer> baseStats, String stat, int level) {
        int base = baseStats.getOrDefault(stat, 100);
        return (int) Math.floor(((2 * base + 31) * level) / 100.0) + 5;
    }

    private void onLogLine(String line) {
        if (TextUtils.nullOrBlank(line)) {
            return;
        }
        try {
            String trimmed = line.trim();
            long now = System.currentTimeMillis();
            // The same message can arrive from both the battle queue and game
            // chat. Ignore exact duplicates that are close together.
            if (trimmed.equals(lastLogLine) && now - lastLogLineAt < 1500L) {
                return;
            }
            lastLogLine = trimmed;
            lastLogLineAt = now;

            int parsedTurn = BattleLogParser.parseTurn(trimmed);
            if (parsedTurn > turnCounter) {
                turnCounter = parsedTurn;
                expireFieldEffects();
            }

            BattleLogParser.MoveUse use = BattleLogParser.parseMoveUse(trimmed);
            if (use != null) {
                String speciesKey = resolveOpponentSpecies(use, trimmed);
                if (speciesKey != null) {
                    memory.recordMove(speciesKey, use.moveName());
                    LearningStore.getInstance().recordMove(speciesKey, use.moveName());
                }
                if (isPlayerMove(use, trimmed)) {
                    MoveData used = MoveResolver.resolve(use.moveName());
                    if (used != null) {
                        lastPlayerMoveId = used.id();
                    }
                }
            }

            if (isOpponentLine(trimmed)) {
                ItemDatabase.ItemInfo item = ItemDatabase.findInText(trimmed);
                if (item != null) {
                    memory.recordItem(currentOpponentKey, item.id());
                }
                AbilityDatabase.AbilityInfo ability = AbilityDatabase.findInText(trimmed);
                if (ability != null && !currentOpponentKey.isEmpty()) {
                    memory.recordAbility(currentOpponentKey, ability.id());
                }
            }

            updateFieldState(trimmed);
        } catch (Exception exception) {
            LOGGER.log(Level.FINE, "Could not parse battle log line: " + line, exception);
        }
    }

    /**
     * Maps the actor of a log line to an opponent species key.
     *
     * <p>This is the part that prevents a move used by the player (or by an
     * ally in a multi battle) from being recorded as an opponent move just
     * because the opponent's name appears later in the same line as the
     * target. Returns {@code null} for player/ally lines.</p>
     */
    /**
     * Detects the player's own move lines to apply the Choice lock. The raw
     * trainer name is checked first because it disambiguates the common case
     * where both sides have the same species.
     */
    private static String actorSegment(String line) {
        if (line == null) {
            return "";
        }
        return line.split("(?iu)\\s+(?:ha\\s+usado|us[óo]|used)\\s+", 2)[0];
    }

    private boolean isPlayerMove(BattleLogParser.MoveUse use, String line) {
        ClientBattle battle = activeBattle;
        Minecraft client = Minecraft.getInstance();
        if (battle == null || client.player == null) {
            return false;
        }
        ClientBattleActor playerActor = battle.getParticipatingActor(client.player.getUUID());
        if (playerActor == null) {
            return false;
        }
        String actor = BattleLogParser.cleanActor(use.actor());
        if (actor.isEmpty()) {
            return false;
        }
        // Only inspect the actor segment. The player's trainer name often
        // appears in the target of an opponent move ("... en Starmie de
        // jack_kai") and must not turn that move into a player Choice lock.
        String actorSegment = TextUtils.normalize(actorSegment(line));
        if (!playerName.isEmpty() && actorSegment.contains(TextUtils.normalize(playerName))) {
            return true;
        }
        for (String marker : OPPONENT_MARKERS) {
            if (actorSegment.contains(TextUtils.normalize(marker))) {
                return false;
            }
        }
        boolean playerActorMatches = matchesPlayerSide(actor, playerActor);
        boolean opponentActorMatches = findOpponentSpecies(battle, playerActor.getSide(), actor) != null;
        if (playerActorMatches != opponentActorMatches) {
            return playerActorMatches;
        }

        // Mirror matches are ambiguous by actor species alone; the target
        // disambiguates which side used the move.
        String target = BattleLogParser.cleanActor(use.target());
        if (matchesPlayerSide(target, playerActor)) {
            return false;
        }
        if (!target.isEmpty() && isOpponentLine(target)) {
            return true;
        }
        return playerActorMatches;
    }

    private String resolveOpponentSpecies(BattleLogParser.MoveUse use, String line) {
        String actor = BattleLogParser.cleanActor(use.actor());
        String target = BattleLogParser.cleanActor(use.target());
        ClientBattle battle = activeBattle;
        Minecraft client = Minecraft.getInstance();
        if (battle == null || client.player == null) {
            return isOpponentLine(line) ? currentOpponentKey : null;
        }

        ClientBattleActor playerActor = battle.getParticipatingActor(client.player.getUUID());
        if (playerActor == null) {
            return isOpponentLine(line) ? currentOpponentKey : null;
        }

        if (actor.isEmpty()) {
            return isOpponentLine(line) ? currentOpponentKey : null;
        }
        if (matchesPlayerSide(actor, playerActor)) {
            return null;
        }

        String species = findOpponentSpecies(battle, playerActor.getSide(), actor);
        if (species != null) {
            return species;
        }

        // A move aimed at our side can only come from the opposing side, even
        // when the actor is a nickname that the roster lookup did not find.
        // This is safe because a player/ally move was already rejected above.
        if (matchesPlayerSide(target, playerActor)) {
            String active = activeOpponentSpecies(battle, playerActor.getSide());
            if (active != null) {
                return active;
            }
            return TextUtils.nullOrBlank(currentOpponentKey) ? null : currentOpponentKey;
        }

        // The actor itself must look like an opponent. Do not fall back to the
        // whole line: it may only contain the opponent as the move's target.
        return isOpponentLine(actor) ? currentOpponentKey : null;
    }

    private String activeOpponentSpecies(ClientBattle battle, ClientBattleSide playerSide) {
        for (ClientBattleSide side : battle.getSides()) {
            if (side == playerSide) {
                continue;
            }
            for (ClientBattleActor opponent : side.getActors()) {
                if (opponent == null) {
                    continue;
                }
                ActiveClientBattlePokemon active = firstActive(opponent);
                if (active != null) {
                    return active.getBattlePokemon().getSpecies().getResourceIdentifier().getPath();
                }
            }
        }
        return null;
    }

    private boolean matchesPlayerSide(String actor, ClientBattleActor playerActor) {
        String actorKey = TextUtils.normalize(actor);
        if (actorKey.isEmpty()) {
            return false;
        }

        if (!playerName.isEmpty()) {
            String playerKey = TextUtils.normalize(playerName);
            if (!playerKey.isEmpty()) {
                if (actorKey.equals(playerKey)) {
                    return true;
                }
                if (actorKey.length() >= 4 && (actorKey.contains(playerKey) || playerKey.contains(actorKey))) {
                    return true;
                }
            }
        }

        ClientBattleSide side = playerActor.getSide();
        if (side != null) {
            for (ClientBattleActor ally : side.getActors()) {
                if (ally == null) {
                    continue;
                }
                if (nameMatches(actor, ally.getDisplayName() == null ? "" : ally.getDisplayName().getString())) {
                    return true;
                }
                for (Pokemon pokemon : ally.getPokemon()) {
                    if (pokemon != null && nameMatches(actor, pokemon)) {
                        return true;
                    }
                }
            }
        }

        for (Pokemon pokemon : myParty()) {
            if (pokemon != null && nameMatches(actor, pokemon)) {
                return true;
            }
        }
        return false;
    }

    private String findOpponentSpecies(ClientBattle battle, ClientBattleSide playerSide, String actor) {
        // First pass: match the Pokémon that is named in the log.
        for (ClientBattleSide side : battle.getSides()) {
            if (side == playerSide) {
                continue;
            }
            for (ClientBattleActor opponent : side.getActors()) {
                if (opponent == null) {
                    continue;
                }
                for (Pokemon pokemon : opponent.getPokemon()) {
                    if (pokemon != null && nameMatches(actor, pokemon)) {
                        return pokemon.getSpecies().getResourceIdentifier().getPath();
                    }
                }
            }
        }
        // Second pass: the log named the trainer instead of the Pokémon.
        for (ClientBattleSide side : battle.getSides()) {
            if (side == playerSide) {
                continue;
            }
            for (ClientBattleActor opponent : side.getActors()) {
                if (opponent == null) {
                    continue;
                }
                String displayName = opponent.getDisplayName() == null ? "" : opponent.getDisplayName().getString();
                if (nameMatches(actor, displayName) || nameMatches(actor, opponent.getShowdownId())) {
                    ActiveClientBattlePokemon active = firstActive(opponent);
                    if (active != null && active.getBattlePokemon() != null) {
                        return active.getBattlePokemon().getSpecies().getResourceIdentifier().getPath();
                    }
                }
            }
        }
        return null;
    }

    private boolean nameMatches(String actor, Pokemon pokemon) {
        if (pokemon == null || pokemon.getSpecies() == null) {
            return false;
        }
        String speciesId = pokemon.getSpecies().getResourceIdentifier().getPath();
        String speciesName = pokemon.getSpecies().getName();
        String displayName = partyDisplayName(pokemon);
        return nameMatches(actor, speciesId)
            || nameMatches(actor, speciesName)
            || nameMatches(actor, displayName);
    }

    private boolean nameMatches(String actor, String candidate) {
        String actorKey = TextUtils.normalize(actor);
        String candidateKey = TextUtils.normalize(candidate);
        if (actorKey.isEmpty() || candidateKey.isEmpty()) {
            return false;
        }
        if (actorKey.equals(candidateKey)) {
            return true;
        }
        // The battle log truncates long names ("Barco..." for Barchomp).
        String prefix = actor;
        if (prefix.endsWith("...")) {
            prefix = prefix.substring(0, prefix.length() - 3);
        } else if (prefix.endsWith("…")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        String prefixKey = TextUtils.normalize(prefix);
        return prefixKey.length() >= 4 && candidateKey.startsWith(prefixKey);
    }

    private boolean isOpponentLine(String line) {
        String normalized = TextUtils.normalize(line);
        if (!playerName.isEmpty() && normalized.contains(TextUtils.normalize(playerName))) {
            return false;
        }
        for (String marker : OPPONENT_MARKERS) {
            if (normalized.contains(TextUtils.normalize(marker))) {
                return true;
            }
        }
        if (!currentOpponentName.isEmpty() && normalized.contains(TextUtils.normalize(currentOpponentName))) {
            return true;
        }
        return !currentOpponentKey.isEmpty() && normalized.contains(currentOpponentKey);
    }

    private static final int WEATHER_TURNS = 5;
    private static final int SCREEN_TURNS = 5;
    private static final int TAILWIND_TURNS = 4;
    private static final int TRICK_ROOM_TURNS = 5;
    private static final int TERRAIN_TURNS = 5;

    private void updateFieldState(String line) {
        String normalized = TextUtils.normalize(line);
        if (normalized.isEmpty()) {
            return;
        }
        boolean opponentLine = isOpponentLine(line);
        int startsAt = Math.max(1, turnCounter);

        // A failed move must not activate a field effect.
        boolean failed = normalized.contains("failed") || normalized.contains("fallo");
        boolean usedMove = normalized.contains("used") || normalized.contains("usado") || normalized.contains("uso");
        if (failed) {
            return;
        }

        // Weather endings are checked before starts because both share words.
        if (containsAny(normalized, "sunlightfaded", "laluzdelsolsedebilito", "sunlightweakened")) {
            conditions = conditions.withWeather(BattleConditions.Weather.NONE);
            weatherExpiresAt = 0;
        } else if (containsAny(normalized, "rainstopped", "dejodellover", "therainstopped")) {
            conditions = conditions.withWeather(BattleConditions.Weather.NONE);
            weatherExpiresAt = 0;
        } else if (containsAny(normalized, "sandstormsubsided", "latormentadearenaamaino")) {
            conditions = conditions.withWeather(BattleConditions.Weather.NONE);
            weatherExpiresAt = 0;
        } else if (containsAny(normalized, "snowstopped", "dejodenevar", "thesnowstopped")) {
            conditions = conditions.withWeather(BattleConditions.Weather.NONE);
            weatherExpiresAt = 0;
        } else if (containsAny(normalized, "sunlightturnedharsh", "luzdelsolseintensifico", "harshsunlight", "solbrilla")) {
            conditions = conditions.withWeather(BattleConditions.Weather.SUN);
            weatherExpiresAt = startsAt + WEATHER_TURNS;
        } else if (containsAny(normalized, "startedtorain", "empezollover", "rainbegan", "lluviaintensa")) {
            conditions = conditions.withWeather(BattleConditions.Weather.RAIN);
            weatherExpiresAt = startsAt + WEATHER_TURNS;
        } else if (containsAny(normalized, "sandstorm", "tormentadearena")) {
            conditions = conditions.withWeather(BattleConditions.Weather.SAND);
            weatherExpiresAt = startsAt + WEATHER_TURNS;
        } else if (containsAny(normalized, "startedtosnow", "empezoanevar", "nevada", "nieve")) {
            conditions = conditions.withWeather(BattleConditions.Weather.SNOW);
            weatherExpiresAt = startsAt + WEATHER_TURNS;
        }

        if (usedMove && (normalized.contains("reflect") || normalized.contains("reflejo"))) {
            conditions = opponentLine
                ? conditions.withScreens(conditions.reflectOnPlayer(), conditions.lightScreenOnPlayer(), true, conditions.lightScreenOnOpponent())
                : conditions.withScreens(true, conditions.lightScreenOnPlayer(), conditions.reflectOnOpponent(), conditions.lightScreenOnOpponent());
            if (opponentLine) {
                opponentReflectExpiresAt = startsAt + SCREEN_TURNS;
            } else {
                playerReflectExpiresAt = startsAt + SCREEN_TURNS;
            }
        }
        if (usedMove && (normalized.contains("lightscreen") || normalized.contains("pantalladeluz"))) {
            conditions = opponentLine
                ? conditions.withScreens(conditions.reflectOnPlayer(), conditions.lightScreenOnPlayer(), conditions.reflectOnOpponent(), true)
                : conditions.withScreens(conditions.reflectOnPlayer(), true, conditions.reflectOnOpponent(), conditions.lightScreenOnOpponent());
            if (opponentLine) {
                opponentLightScreenExpiresAt = startsAt + SCREEN_TURNS;
            } else {
                playerLightScreenExpiresAt = startsAt + SCREEN_TURNS;
            }
        }

        if (usedMove && (normalized.contains("tailwind") || normalized.contains("vientoafin"))) {
            conditions = conditions.withTailwind(!opponentLine, true);
            if (opponentLine) {
                opponentTailwindExpiresAt = startsAt + TAILWIND_TURNS;
            } else {
                playerTailwindExpiresAt = startsAt + TAILWIND_TURNS;
            }
        }

        if (usedMove && (normalized.contains("trickroom") || normalized.contains("espacioraro"))) {
            // Using Trick Room while it is active cancels it.
            conditions = conditions.withTrickRoom(!conditions.trickRoom());
            trickRoomExpiresAt = conditions.trickRoom() ? startsAt + TRICK_ROOM_TURNS : 0;
        }

        if (normalized.contains("electricterrain") || normalized.contains("campoelectrico")) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.ELECTRIC);
            terrainExpiresAt = startsAt + TERRAIN_TURNS;
        } else if (normalized.contains("grassyterrain") || normalized.contains("campodehierba")) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.GRASSY);
            terrainExpiresAt = startsAt + TERRAIN_TURNS;
        } else if (normalized.contains("psychicterrain") || normalized.contains("campopsiquico")) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.PSYCHIC);
            terrainExpiresAt = startsAt + TERRAIN_TURNS;
        } else if (normalized.contains("mistyterrain") || normalized.contains("campodeniebla")) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.MISTY);
            terrainExpiresAt = startsAt + TERRAIN_TURNS;
        } else if (normalized.contains("terrainreturnedtonormal") || normalized.contains("elcampovolvioalanormalidad")) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.NONE);
            terrainExpiresAt = 0;
        }

        if (usedMove && (normalized.contains("stealthrock") || normalized.contains("tramparocas"))) {
            // If the opponent sets hazards, they land on the player's side;
            // if the player sets them, they land on the opponent's side.
            conditions = conditions.withStealthRock(opponentLine);
        }
        if (usedMove && (normalized.contains("stickyweb") || normalized.contains("redviscosa"))) {
            conditions = conditions.withStickyWeb(opponentLine);
        }
        // "Spikes" can also appear in damage messages, so only the move line
        // adds a layer. Damage messages are skipped by the usedMove check.
        if (usedMove && (normalized.contains("spikes") || normalized.contains("puas"))) {
            conditions = conditions.withSpikes(opponentLine);
        }
        
        // Battle end detection (victory/defeat) for streak tracking
        if (containsAny(normalized, "victoria", "victory", "won", "ganaste", "has won")) {
            handleBattleEnd(true);
        } else if (containsAny(normalized, "derrota", "defeat", "lost", "perdiste", "has lost", "se rindio", "forfeit")) {
            handleBattleEnd(false);
        }
    }
    
    private void handleBattleEnd(boolean victory) {
        // Detect if this is a tower battle
        Minecraft client = Minecraft.getInstance();
        boolean isTower = client.screen != null && 
            client.screen.getClass().getName().startsWith("net.diosesmon.client.torrebatalla.");
        
        if (isTower) {
            inTowerBattle = true;
            if (victory) {
                currentStreak++;
            } else {
                currentStreak = 0;
            }
        } else {
            inTowerBattle = false;
        }
    }

    private void expireFieldEffects() {
        int turn = Math.max(1, turnCounter);
        if (weatherExpiresAt > 0 && turn >= weatherExpiresAt) {
            conditions = conditions.withWeather(BattleConditions.Weather.NONE);
            weatherExpiresAt = 0;
        }
        if (playerReflectExpiresAt > 0 && turn >= playerReflectExpiresAt) {
            conditions = conditions.withScreens(false, conditions.lightScreenOnPlayer(),
                conditions.reflectOnOpponent(), conditions.lightScreenOnOpponent());
            playerReflectExpiresAt = 0;
        }
        if (playerLightScreenExpiresAt > 0 && turn >= playerLightScreenExpiresAt) {
            conditions = conditions.withScreens(conditions.reflectOnPlayer(), false,
                conditions.reflectOnOpponent(), conditions.lightScreenOnOpponent());
            playerLightScreenExpiresAt = 0;
        }
        if (opponentReflectExpiresAt > 0 && turn >= opponentReflectExpiresAt) {
            conditions = conditions.withScreens(conditions.reflectOnPlayer(), conditions.lightScreenOnPlayer(),
                false, conditions.lightScreenOnOpponent());
            opponentReflectExpiresAt = 0;
        }
        if (opponentLightScreenExpiresAt > 0 && turn >= opponentLightScreenExpiresAt) {
            conditions = conditions.withScreens(conditions.reflectOnPlayer(), conditions.lightScreenOnPlayer(),
                conditions.reflectOnOpponent(), false);
            opponentLightScreenExpiresAt = 0;
        }
        if (playerTailwindExpiresAt > 0 && turn >= playerTailwindExpiresAt) {
            conditions = conditions.withTailwind(true, false);
            playerTailwindExpiresAt = 0;
        }
        if (opponentTailwindExpiresAt > 0 && turn >= opponentTailwindExpiresAt) {
            conditions = conditions.withTailwind(false, false);
            opponentTailwindExpiresAt = 0;
        }
        if (trickRoomExpiresAt > 0 && turn >= trickRoomExpiresAt) {
            conditions = conditions.withTrickRoom(false);
            trickRoomExpiresAt = 0;
        }
        if (terrainExpiresAt > 0 && turn >= terrainExpiresAt) {
            conditions = conditions.withTerrain(BattleConditions.Terrain.NONE);
            terrainExpiresAt = 0;
        }
    }

    private void clearFieldExpiries() {
        weatherExpiresAt = 0;
        playerReflectExpiresAt = 0;
        playerLightScreenExpiresAt = 0;
        opponentReflectExpiresAt = 0;
        opponentLightScreenExpiresAt = 0;
        playerTailwindExpiresAt = 0;
        opponentTailwindExpiresAt = 0;
        trickRoomExpiresAt = 0;
        terrainExpiresAt = 0;
    }

    private static boolean containsAny(String normalized, String... needles) {
        for (String needle : needles) {
            if (normalized.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String sequenceToString(FormattedCharSequence sequence) {
        if (sequence == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        sequence.accept((index, style, codePoint) -> {
            builder.appendCodePoint(codePoint);
            return true;
        });
        return builder.toString();
    }

    /** Used by the commands/debug HUD. */
    public String describeCurrentBattle() {
        BattleSnapshot current = snapshot;
        if (current == null) {
            return "No hay batalla activa.";
        }
        return current.playerActive().name() + " vs " + current.opponentActive().name();
    }

    /** Exposed for the HUD's compact rival card. */
    public String getCurrentOpponentKey() {
        return currentOpponentKey;
    }
}
