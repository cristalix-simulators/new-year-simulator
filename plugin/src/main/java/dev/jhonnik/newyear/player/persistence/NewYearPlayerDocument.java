package dev.jhonnik.newyear.player.persistence;

import dev.jhonnik.newyear.cat.CatPlayerState;
import dev.jhonnik.newyear.gift.sleigh.CraftDeliveryState;
import dev.jhonnik.newyear.elf.ElfWorkforceState;
import dev.jhonnik.newyear.guide.GuideGiftState;
import dev.jhonnik.newyear.patron.PatronState;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.jhonnik.newyear.recycler.RecyclerState;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftState;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class NewYearPlayerDocument extends SimulatorPlayerDocument<NewYearPlayer> {

    private CraftDeliveryState craftDelivery = new CraftDeliveryState();

    private boolean questPetSlotUnlocked;

    private List<ToolDocument> tools = new ArrayList<>();
    private Map<String, String> selectedToolNames = new HashMap<>();

    private Map<Integer, RecyclerState> flowerRecyclers = new LinkedHashMap<>();
    private Map<Integer, RecyclerState> woodRecyclers = new LinkedHashMap<>();

    private Map<String, Long> toyMachineCooldownEndsAt = new HashMap<>();
    private long nextFreeToySpinAt;

    private WrappingPaperCraftState wrappingPaperCraft;
    private Map<Integer, WrappingPaperCraftState> wrappingPaperCrafts;

    private ElfWorkforceState elfWorkforce = new ElfWorkforceState();

    private Map<String, Long> fortuneWheelAvailableAt = new HashMap<>();

    private PatronState patrons = new PatronState();

    private CatPlayerState cats = new CatPlayerState();

    private GuideGiftState guideGift = new GuideGiftState();

    @Override
    protected NewYearPlayer createPlayer(UUID playerId) {
        return new NewYearPlayer(playerId);
    }

    @Override
    protected PlayerSettingsDocument<NewYearPlayerSettings> createSettings() {
        return new NewYearPlayerSettingsDocument();
    }

    @Override
    public void write(NewYearPlayer player) {
        super.write(player);
        setCraftDelivery(player.getCraftDelivery());
        setQuestPetSlotUnlocked(player.isQuestPetSlotUnlocked());

        setGuideGift(player.getGuideGift().copy());

        setFortuneWheelAvailableAt(new HashMap<>(player.getFortuneWheelAvailableAt()));

        setTools(player.getTools().values().stream()
                .map(tool -> GameObjectDocument.<Tool, ToolDocument>from(tool))
                .toList()
        );

        setSelectedToolNames(new HashMap<>(player.getSelectedToolNames()));

        setFlowerRecyclers(new LinkedHashMap<>(player.getFlowerRecyclers()));
        setWoodRecyclers(new LinkedHashMap<>(player.getWoodRecyclers()));

        setToyMachineCooldownEndsAt(new HashMap<>(player.getToyMachineCooldownEndsAt()));
        setNextFreeToySpinAt(player.getNextFreeToySpinAt());

        setWrappingPaperCraft(null);
        setWrappingPaperCrafts(new LinkedHashMap<>(player.getWrappingPaperCrafts()));

        setElfWorkforce(player.getElfWorkforce());

        setPatrons(player.getPatrons().copy());

        setCats(player.getCats().copy());
    }

    @Override
    public NewYearPlayer read() {
        NewYearPlayer player = super.read();
        player.setCraftDelivery(craftDelivery == null ? new CraftDeliveryState() : craftDelivery);
        player.setQuestPetSlotUnlocked(questPetSlotUnlocked);
        if ("artifacts".equals(player.getGuideState().getCurrentStageId())) {
            player.getGuideState().setCurrentStageId("important-npcs");
        }

        player.setGuideGift(guideGift == null ? new GuideGiftState() : guideGift.copy());

        player.setFortuneWheelAvailableAt(
                fortuneWheelAvailableAt == null ? new HashMap<>() : new HashMap<>(fortuneWheelAvailableAt)
        );

        player.setTools(getTools().stream()
                .map(ToolDocument::to)
                .collect(Collectors.toMap(Tool::getName, tool -> tool))
        );

        player.setSelectedToolNames(
                selectedToolNames == null
                        ? new HashMap<>()
                        : new HashMap<>(selectedToolNames)
        );

        player.setFlowerRecyclers(flowerRecyclers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(flowerRecyclers));
        player.setWoodRecyclers(woodRecyclers == null ? new LinkedHashMap<>() : new LinkedHashMap<>(woodRecyclers));

        player.setToyMachineCooldownEndsAt(
                toyMachineCooldownEndsAt == null
                        ? new HashMap<>()
                        : new HashMap<>(toyMachineCooldownEndsAt)
        );

        player.setNextFreeToySpinAt(nextFreeToySpinAt);

        player.setWrappingPaperCrafts(wrappingPaperCrafts == null
                ? migrateWrappingPaperCraft()
                : new LinkedHashMap<>(wrappingPaperCrafts));

        player.setElfWorkforce(elfWorkforce == null ? new ElfWorkforceState() : elfWorkforce);

        player.setPatrons(patrons == null ? new PatronState() : patrons.copy());

        player.setCats(cats == null ? new CatPlayerState() : cats.copy());

        return player;
    }

    private Map<Integer, WrappingPaperCraftState> migrateWrappingPaperCraft() {
        Map<Integer, WrappingPaperCraftState> states = new LinkedHashMap<>();
        if (wrappingPaperCraft == null) {
            return states;
        }

        for (var order : wrappingPaperCraft.getOrders()) {
            states.computeIfAbsent(order.getLevel(), ignored -> new WrappingPaperCraftState()).getOrders().add(order);
        }
        if (!wrappingPaperCraft.getOrders().isEmpty()) {
            int activeLevel = wrappingPaperCraft.getOrders().getFirst().getLevel();
            WrappingPaperCraftState active = states.get(activeLevel);
            active.setActiveStartedAt(wrappingPaperCraft.getActiveStartedAt());
            active.setActiveFinishesAt(wrappingPaperCraft.getActiveFinishesAt());
        }
        wrappingPaperCraft.getReadyOutputs().forEach((key, quantity) -> {
            int level = WrappingPaperCraftState.outputLevel(key);
            states.computeIfAbsent(level, ignored -> new WrappingPaperCraftState())
                    .getReadyOutputs().put(key, quantity);
        });
        return states;
    }
}
