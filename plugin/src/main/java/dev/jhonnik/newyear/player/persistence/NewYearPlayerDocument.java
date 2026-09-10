package dev.jhonnik.newyear.player.persistence;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;

import java.util.UUID;

public class NewYearPlayerDocument extends SimulatorPlayerDocument<NewYearPlayer> {

    @Override
    protected NewYearPlayer createPlayer(UUID playerId) {
        return new NewYearPlayer(playerId);
    }

    @Override
    protected PlayerSettingsDocument<NewYearPlayerSettings> createSettings() {
        return new PlayerSettingsDocument<>();
    }
}
