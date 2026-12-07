package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.experimental.UtilityClass;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;

/**
 * Chat answers of the staff commands, translated by the client of the receiver.
 */
@UtilityClass
public class StaffMessages {

    public static BaseComponent[] of(String key, Object... arguments) {
        return new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(key, arguments))};
    }

}
