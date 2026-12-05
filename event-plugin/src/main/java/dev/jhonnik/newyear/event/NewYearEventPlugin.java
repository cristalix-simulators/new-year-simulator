package dev.jhonnik.newyear.event;

import dev.jhonnik.newyear.event.config.NewYearEventConfigModule;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;

/**
 * The plugin of the arena realm. Arena games run here, away from the simulator: no simulator players, huds or menus.
 */
public final class NewYearEventPlugin extends EventPlugin {

    @Override
    public void init() {
        ObjectMapper objectMapper = registerModule(new ObjectMapperModule()).buildMapper();
        NewYearEventConfigModule configModule = registerModule(new NewYearEventConfigModule(objectMapper));
        registerModule(new WadaModule(this, false));
        registerModule(new NewYearEventModule(this, objectMapper, configModule));
    }

}
