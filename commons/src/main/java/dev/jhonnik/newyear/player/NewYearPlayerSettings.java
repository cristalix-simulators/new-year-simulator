package dev.jhonnik.newyear.player;

import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NewYearPlayerSettings extends SimulatorPlayerSettings {

    private boolean enableSomething = true;
}
