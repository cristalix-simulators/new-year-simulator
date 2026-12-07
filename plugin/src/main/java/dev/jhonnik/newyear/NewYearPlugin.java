package dev.jhonnik.newyear;

import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.persistence.ArtifactDocument;
import dev.jhonnik.newyear.config.NewYearConfigModule;
import dev.jhonnik.newyear.event.NewYearEventProperties;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.persistent.FlowerDocument;
import dev.jhonnik.newyear.friend.FriendBoostModule;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.config.persistent.GiftDocument;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonData;
import dev.jhonnik.newyear.gift.sleigh.SleighStationData;
import dev.jhonnik.newyear.guide.requirement.DeliverGuideGiftRequirement;
import dev.jhonnik.newyear.guide.requirement.HaveGuideItemRequirement;
import dev.jhonnik.newyear.guide.requirement.RollPatronRequirement;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.abuse.persistent.AbuseRouletteItemDocument;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paint.persistent.PaintDocument;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.paper.persistent.PaperDocument;
import dev.jhonnik.newyear.player.persistence.NewYearPlayerSettingsDocument;
import dev.jhonnik.newyear.recycler.RecyclerBarData;
import dev.jhonnik.newyear.santa.visual.SantaVisualData;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.machine.ToyMachineVisualData;
import dev.jhonnik.newyear.toy.persistent.ToyDocument;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.tree.wood.config.persistent.WoodDocument;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonData;
import dev.jhonnik.newyear.wrappingpaper.persistent.WrappingPaperDocument;
import dev.matswuuu.simulator.SimulatorPlugin;
import dev.jhonnik.newyear.abuse.AbuseModule;
import dev.matswuuu.simulator.database.MongoModule;
import dev.matswuuu.simulator.jackson.ObjectMapperModule;
import dev.matswuuu.simulator.wada.WadaModule;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.jsontype.NamedType;

@Slf4j
public final class NewYearPlugin extends SimulatorPlugin {

    @Override
    public void init() {
        ObjectMapperModule objectMapperModule = registerModule(
                new ObjectMapperModule()
                        .configure(builder -> builder.registerSubtypes(
                                new NamedType(NewYearEventProperties.class, "new-year"),
                                new NamedType(NewYearPlayerSettingsDocument.class, NewYearPlayerSettingsDocument.TYPE),

                                new NamedType(Artifact.class, Artifact.TYPE),
                                new NamedType(ArtifactDocument.class, Artifact.TYPE),

                                new NamedType(Flower.class, Flower.TYPE),
                                new NamedType(FlowerDocument.class, Flower.TYPE),

                                new NamedType(AbuseBannerData.class, AbuseBannerData.TYPE),
                                new NamedType(FlowerVisualData.class, FlowerVisualData.TYPE),

                                new NamedType(Gift.class, Gift.TYPE),
                                new NamedType(GiftDocument.class, Gift.TYPE),

                                new NamedType(Wood.class, Wood.TYPE),
                                new NamedType(WoodDocument.class, Wood.TYPE),

                                new NamedType(Tool.class, Tool.TYPE),
                                new NamedType(ToolDocument.class, Tool.TYPE),

                                new NamedType(AbuseRouletteItem.class, AbuseRouletteItem.TYPE),
                                new NamedType(AbuseRouletteItemDocument.class, AbuseRouletteItem.TYPE),

                                new NamedType(Paint.class, Paint.TYPE),
                                new NamedType(PaintDocument.class, Paint.TYPE),

                                new NamedType(Paper.class, Paper.TYPE),
                                new NamedType(PaperDocument.class, Paper.TYPE),

                                new NamedType(WrappingPaper.class, WrappingPaper.TYPE),
                                new NamedType(WrappingPaperDocument.class, WrappingPaper.TYPE),

                                new NamedType(Toy.class, Toy.TYPE),
                                new NamedType(ToyDocument.class, Toy.TYPE),

                                new NamedType(ToyMachineVisualData.class, ToyMachineVisualData.TYPE),

                                new NamedType(RecyclerBarData.class, RecyclerBarData.TYPE),

                                new NamedType(WrappingPaperCraftButtonData.class, WrappingPaperCraftButtonData.TYPE),

                                new NamedType(GiftCraftButtonData.class, GiftCraftButtonData.TYPE),

                                new NamedType(SantaVisualData.class, SantaVisualData.TYPE),
                                new NamedType(SleighStationData.class, SleighStationData.TYPE),

                                new NamedType(HaveGuideItemRequirement.class, HaveGuideItemRequirement.TYPE),
                                new NamedType(DeliverGuideGiftRequirement.class, DeliverGuideGiftRequirement.TYPE),
                                new NamedType(RollPatronRequirement.class, RollPatronRequirement.TYPE),
                                new NamedType(GuideActionRequirement.class, GuideActionRequirement.TYPE)
                        ))
        );

        ObjectMapper objectMapper = objectMapperModule.buildMapper();

        NewYearConfigModule configModule = registerModule(new NewYearConfigModule(objectMapper));

        registerModule(new MongoModule(this, objectMapper, configModule.getMongoConfig()));

        registerModule(new WadaModule(this, true));

        FriendBoostModule friendBoostModule = registerModule(
                new FriendBoostModule(this, configModule.getFriendBoostConfig())
        );

        AbuseModule abuseModule = registerModule(
                new AbuseModule(this, configModule.getAbuseConfig())
        );

        registerModule(new NewYearModule(
                this,
                objectMapper,
                configModule,
                friendBoostModule.getService(),
                abuseModule.getService()
        ));

        log.info("New Year Simulator initialized.");
    }
}
