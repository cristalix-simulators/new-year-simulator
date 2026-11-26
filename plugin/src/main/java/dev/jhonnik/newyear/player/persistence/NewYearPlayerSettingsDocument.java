package dev.jhonnik.newyear.player.persistence;

import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class NewYearPlayerSettingsDocument extends PlayerSettingsDocument<NewYearPlayerSettings> {

    public static final String TYPE = "new-year";
    private boolean fallingSnow = true;

    @Override
    public NewYearPlayerSettingsDocument write(NewYearPlayerSettings settings) {
        super.write(settings);
        fallingSnow = settings.isFallingSnow();
        return this;
    }

    @Override
    public NewYearPlayerSettings read(SimulatorPlayer player) {
        NewYearPlayerSettings settings = super.read(player);
        settings.setFallingSnow(fallingSnow);
        return settings;
    }
}
