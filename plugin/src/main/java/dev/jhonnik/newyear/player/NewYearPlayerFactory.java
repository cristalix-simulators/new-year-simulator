package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.player.persistence.NewYearPlayerDocument;
import dev.matswuuu.simulator.player.SimulatorPlayerFactory;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;

import java.util.UUID;

public class NewYearPlayerFactory extends SimulatorPlayerFactory<NewYearPlayer> {

    @Override
    public Class<? extends SimulatorPlayerDocument<NewYearPlayer>> getDocumentClass() {
        return NewYearPlayerDocument.class;
    }

    @Override
    public NewYearPlayer createPlayer(UUID playerId) {
        return new NewYearPlayer(playerId);
    }
}
