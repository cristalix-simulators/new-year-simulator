package dev.jhonnik.newyear;

import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.event.NewYearEventProperties;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.persistent.FlowerDocument;
import dev.jhonnik.newyear.flower.tool.FlowerTool;
import dev.jhonnik.newyear.flower.tool.persistent.FlowerToolDocument;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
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
                                new NamedType(NewYearEventProperties.class, "new-year"),

                                new NamedType(Flower.class, Flower.TYPE),
                                new NamedType(FlowerDocument.class, Flower.TYPE),

                                new NamedType(FlowerVisualData.class, FlowerVisualData.TYPE),

                                new NamedType(Gift.class, Gift.TYPE),
                                new NamedType(GiftDocument.class, Gift.TYPE),

                                new NamedType(FlowerTool.class, FlowerTool.TYPE),
                                new NamedType(FlowerToolDocument.class, FlowerTool.TYPE)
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
