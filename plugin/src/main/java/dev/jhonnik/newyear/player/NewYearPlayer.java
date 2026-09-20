package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.flower.FlowerPosition;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.player.persistence.NewYearPlayerDocument;
import dev.jhonnik.newyear.recycler.RecyclerState;
import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class NewYearPlayer extends SimulatorPlayer {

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
    private RecyclerState flowerRecycler = new RecyclerState();

    @Getter
    @Setter
    private RecyclerState woodRecycler = new RecyclerState();

    @Getter
    @Setter
    private Map<String, Long> toyMachineCooldownEndsAt = new HashMap<>();

    public NewYearPlayer(UUID id) {
        super(id);
    }

    @Override
    public SimulatorPlayerInventory createInventory() {
        return new NewYearPlayerInventory();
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
