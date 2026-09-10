package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.player.persistence.NewYearPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class NewYearPlayer extends SimulatorPlayer {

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
}
