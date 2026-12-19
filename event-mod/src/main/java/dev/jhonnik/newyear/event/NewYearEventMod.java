package dev.jhonnik.newyear.event;

import dev.jhonnik.newyear.event.common.ArenaHudManager;
import dev.jhonnik.newyear.event.hydra.FrostHydraManager;
import dev.jhonnik.newyear.event.race.RaceManager;
import dev.jhonnik.newyear.event.sumo.SnowSumoManager;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.Mod;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.settings.KeyBind;
import org.lwjgl.input.Keyboard;

/**
 * The mod of the arena realm. It is not built on the simulator mod, so there are no simulator huds, menus or binds:
 * only what the arena games need.
 */
public class NewYearEventMod extends Mod {

    public static KeyBind SUMO_DASH;
    public static KeyBind RACE_BOOST;
    public static KeyBind HIDE_PLAYERS;

    @Override
    public String getBindCategory() {
        return "New Year Simulator";
    }

    @Override
    protected void registerBinds() {
        super.registerBinds();
        SUMO_DASH = KeyBind.of(
                NewYearI18n.KEYBIND_SUMO_DASH,
                Keyboard.KEY_R,
                () -> getBean(SnowSumoManager.class).dash()
        );
        RACE_BOOST = KeyBind.of(
                NewYearI18n.KEYBIND_RACE_BOOST,
                Keyboard.KEY_F,
                () -> getBean(RaceManager.class).boost()
        );
        HIDE_PLAYERS = KeyBind.of(
                SimulatorI18n.MENU_KEYBIND_HIDE_PLAYERS,
                Keyboard.KEY_H,
                () -> getBean(RaceManager.class).togglePlayers()
        );
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        ArenaHudManager arenaHud = new ArenaHudManager();
        registerBean(arenaHud);
        registerBean(new SnowSumoManager(arenaHud));
        registerBean(new RaceManager(arenaHud));
        registerBean(new FrostHydraManager(arenaHud));
    }

}
