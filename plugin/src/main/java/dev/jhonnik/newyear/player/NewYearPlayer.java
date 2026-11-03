package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.cat.CatPlayerState;
import dev.jhonnik.newyear.elf.ElfWorkforceState;
import dev.jhonnik.newyear.flower.FlowerPosition;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.delivery.order.menu.DeliveryOrderView;
import dev.jhonnik.newyear.guide.GuideGiftState;
import dev.jhonnik.newyear.patron.PatronState;
import dev.jhonnik.newyear.player.persistence.NewYearPlayerDocument;
import dev.jhonnik.newyear.recycler.RecyclerState;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.toy.machine.ToyMachinePlayerState;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftState;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

public class NewYearPlayer extends SimulatorPlayer {

    @Override
    public void setSettings(SimulatorPlayerSettings settings) {
        if (settings instanceof NewYearPlayerSettings next && !next.hasShowOtherGiftThrows()) {
            boolean visible = !(getSettings() instanceof NewYearPlayerSettings previous) || previous.isShowOtherGiftThrows();
            next.setShowOtherGiftThrows(visible);
        }
        super.setSettings(settings);
    }

    public static final int INITIAL_GIFT_STORAGE_CAPACITY = 100;
    public static final String GIFT_STORAGE_DONATE_ID = "gift-storage-donate-slots";
    public static final int GIFT_STORAGE_DONATE_BONUS = 100;

    @Getter
    @Setter
    private Map<String, Tool> tools = new HashMap<>();

    @Getter
    @Setter
    private Map<String, String> selectedToolNames = new HashMap<>();

    @Getter
    private final Map<FlowerPosition, SpawnedFlower> flowers = new HashMap<>();

    @Getter
    @Setter
    private Map<Integer, RecyclerState> flowerRecyclers = new LinkedHashMap<>();

    @Getter
    @Setter
    private Map<Integer, RecyclerState> woodRecyclers = new LinkedHashMap<>();

    @Getter
    @Setter
    private Map<String, Long> toyMachineCooldownEndsAt = new HashMap<>();

    @Getter @Setter
    private ToyMachinePlayerState toyMachineState = new ToyMachinePlayerState();

    @Getter
    @Setter
    private WrappingPaperCraftState wrappingPaperCraft = new WrappingPaperCraftState();

    @Getter
    @Setter
    private List<Gift> giftStorage = new ArrayList<>();

    @Getter
    @Setter
    private int giftStorageCapacity = INITIAL_GIFT_STORAGE_CAPACITY;

    @Getter
    @Setter
    private ElfWorkforceState elfWorkforce = new ElfWorkforceState();

    @Getter
    @Setter
    private String pendingElfOfflineReport;

    @Getter
    @Setter
    private String pendingRecyclerOfflineReport;

    @Getter
    @Setter
    private List<DeliveryOrderView> pendingDeliveryHistory = new ArrayList<>();

    @Getter
    @Setter
    private Map<String, Long> fortuneWheelAvailableAt = new HashMap<>();

    @Getter
    @Setter
    private PatronState patrons = new PatronState();

    @Getter
    @Setter
    private CatPlayerState cats = new CatPlayerState();

    @Getter
    @Setter
    private GuideGiftState guideGift = new GuideGiftState();

    public NewYearPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerInventory createInventory() {
        return new NewYearPlayerInventory(this);
    }

    @Override
    public SimulatorPlayerSettings createSettings() {
        return new NewYearPlayerSettings();
    }

    @Override
    public SimulatorPlayerDocument<? extends SimulatorPlayer> toDocument() {
        NewYearPlayerDocument document = new NewYearPlayerDocument();
        document.write(this);
        return document;
    }

    public int getEffectiveGiftStorageCapacity() {
        return giftStorageCapacity + (hasPerk(GIFT_STORAGE_DONATE_ID) ? GIFT_STORAGE_DONATE_BONUS : 0);
    }

    public void addTool(Tool tool) {
        tools.put(tool.getName(), tool);
    }

    public Optional<Tool> getTool(String toolName) {
        return Optional.ofNullable(tools.get(toolName));
    }

    public boolean hasTool(String toolName) {
        return tools.containsKey(toolName);
    }

    public Optional<Tool> getSelectedTool(String category) {
        String toolName = selectedToolNames.get(category);
        Tool tool = tools.get(toolName);

        if (tool == null) {
            return Optional.empty();
        }

        if (!category.equals(tool.getCategory())) {
            return Optional.empty();
        }

        return Optional.of(tool);
    }

    public void selectTool(String category, String toolName) {
        Tool tool = tools.get(toolName);

        if (tool == null) {
            throw new IllegalArgumentException("Player does not own tool '" + toolName + "'");
        }

        if (!category.equals(tool.getCategory())) {
            throw new IllegalArgumentException("Tool '" + toolName + "' does not belong to category '" + category + "'");
        }

        selectedToolNames.put(category, toolName);
    }
}
