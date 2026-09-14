package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.flower.FlowerPosition;
import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.flower.tool.FlowerTool;
import dev.jhonnik.newyear.player.persistence.NewYearPlayerDocument;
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
    private Map<String, FlowerTool> flowerTools = new HashMap<>();

    @Getter
    @Setter
    private String selectedFlowerToolName;

    @Getter
    private final Map<FlowerPosition, SpawnedFlower> flowers = new HashMap<>();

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

    public void addFlowerTool(FlowerTool flowerTool) {
        flowerTools.put(flowerTool.getName(), flowerTool);
    }

    public Optional<FlowerTool> getFlowerTool(String name) {
        return Optional.ofNullable(flowerTools.get(name));
    }

    public Optional<FlowerTool> getSelectedFlowerTool() {
        return Optional.ofNullable(flowerTools.get(selectedFlowerToolName));
    }

    public boolean hasFlowerTool(String name) {
        return flowerTools.containsKey(name);
    }
}
