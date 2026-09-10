package dev.jhonnik.newyear;

import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.event.NewYearEventProperties;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.NamedType;

public final class NewYearPlugin extends SimulatorPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(
                new ObjectMapperModule()
                        .configure(builder -> builder.registerSubtypes(
                                new NamedType(NewYearEventProperties.class, "new-year")
                        ))
        );

        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        NewYearConfigModule configModule = registerModule(new NewYearConfigModule(objectMapper));

        registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));
        registerModule(new WadaModule(this, true));
        registerModule(new NewYearModule(this, objectMapper, configModule));

        getLogger().info("New Year Simulator initialized");
    }
}
