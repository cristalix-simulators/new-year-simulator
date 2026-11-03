package dev.jhonnik.newyear.config;

import dev.jhonnik.newyear.artifact.config.ArtifactConfig;
import dev.jhonnik.newyear.cat.config.CatConfig;
import dev.jhonnik.newyear.daynight.config.DayNightConfig;
import dev.jhonnik.newyear.elf.config.ElfConfig;
import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.tool.config.FlowerToolConfig;
import dev.jhonnik.newyear.fortune.config.FortuneWheelConfig;
import dev.jhonnik.newyear.friend.config.FriendBoostConfig;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.storage.config.GiftStorageConfig;
import dev.jhonnik.newyear.paint.config.PaintConfig;
import dev.jhonnik.newyear.paper.config.PaperConfig;
import dev.jhonnik.newyear.patron.config.PatronConfig;
import dev.jhonnik.newyear.recycler.config.RecyclerConfig;
import dev.jhonnik.newyear.santa.config.SantaEventConfig;
import dev.jhonnik.newyear.snowflake.config.SnowflakesConfig;
import dev.jhonnik.newyear.sound.config.NewYearSoundConfig;
import dev.jhonnik.newyear.tool.config.ToolConfig;
import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.jhonnik.newyear.tree.config.TreeConfig;
import dev.jhonnik.newyear.tree.tool.config.TreeToolConfig;
import dev.jhonnik.newyear.tree.wood.config.WoodConfig;
import dev.jhonnik.newyear.ui.config.MenuThemeConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.ConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Getter
public final class NewYearConfigModule extends ConfigModule {

    private static final PathMatcher ROOT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/*");
    private static final PathMatcher PATH_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/new-year/**");
    private static final PathMatcher EVENT_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/new-year/event/**");

    private ConfigSupplier<ArtifactConfig> artifactConfig;
    private ConfigSupplier<FlowerConfig> flowerConfig;
    private ConfigSupplier<GiftConfig> giftConfig;
    private ConfigSupplier<ToolConfig> toolConfig;
    private ConfigSupplier<FlowerToolConfig> flowerToolConfig;
    private ConfigSupplier<TreeConfig> treeConfig;
    private ConfigSupplier<TreeToolConfig> treeToolConfig;
    private ConfigSupplier<WoodConfig> woodConfig;
    private ConfigSupplier<PaintConfig> paintConfig;
    private ConfigSupplier<PaperConfig> paperConfig;
    private ConfigSupplier<WrappingPaperConfig> wrappingPaperConfig;
    private ConfigSupplier<RecyclerConfig> recyclerConfig;
    private ConfigSupplier<ToyConfig> toyConfig;
    private ConfigSupplier<ToyMachineConfig> toyMachineConfig;
    private ConfigSupplier<WrappingPaperCraftConfig> wrappingPaperCraftConfig;
    private ConfigSupplier<GiftStorageConfig> giftStorageConfig;
    private ConfigSupplier<GiftCraftConfig> giftCraftConfig;
    private ConfigSupplier<DayNightConfig> dayNightConfig;
    private ConfigSupplier<GiftDeliveryConfig> giftDeliveryConfig;
    private ConfigSupplier<SnowflakesConfig> snowflakesConfig;
    private ConfigSupplier<ElfConfig> elfConfig;
    private ConfigSupplier<SantaEventConfig> santaEventConfig;
    private ConfigSupplier<FriendBoostConfig> friendBoostConfig;
    private ConfigSupplier<FortuneWheelConfig> fortuneWheelConfig;
    private ConfigSupplier<MenuThemeConfig> menuThemeConfig;
    private ConfigSupplier<PatronConfig> patronConfig;
    private ConfigSupplier<CatConfig> catConfig;
    private ConfigSupplier<NewYearSoundConfig> soundConfig;

    public NewYearConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return path -> ROOT_MATCHER.matches(path)
                || (PATH_MATCHER.matches(path) && !EVENT_MATCHER.matches(path));
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        artifactConfig = service.registerConfig(ArtifactConfig.class, "newYear.artifact");
        flowerConfig = service.registerConfig(FlowerConfig.class, "newYear.flower");
        giftConfig = service.registerConfig(GiftConfig.class, "newYear.gift");
        toolConfig = service.registerConfig(ToolConfig.class, "newYear.tool");
        flowerToolConfig = service.registerConfig(FlowerToolConfig.class, "newYear.flowerTool");
        treeConfig = service.registerConfig(TreeConfig.class, "newYear.tree");
        treeToolConfig = service.registerConfig(TreeToolConfig.class, "newYear.treeTool");
        woodConfig = service.registerConfig(WoodConfig.class, "newYear.wood");
        paintConfig = service.registerConfig(PaintConfig.class, "newYear.paint");
        paperConfig = service.registerConfig(PaperConfig.class, "newYear.paper");
        wrappingPaperConfig = service.registerConfig(WrappingPaperConfig.class, "newYear.wrappingPaper");
        recyclerConfig = service.registerConfig(RecyclerConfig.class, "newYear.recycler");
        toyConfig = service.registerConfig(ToyConfig.class, "newYear.toy");
        toyMachineConfig = service.registerConfig(ToyMachineConfig.class, "newYear.toyMachine");
        wrappingPaperCraftConfig = service.registerConfig(WrappingPaperCraftConfig.class, "newYear.wrappingPaperCraft");
        giftStorageConfig = service.registerConfig(GiftStorageConfig.class, "newYear.giftStorage");
        giftCraftConfig = service.registerConfig(GiftCraftConfig.class, "newYear.giftCraft");
        dayNightConfig = service.registerConfig(DayNightConfig.class, "newYear.dayNight");
        giftDeliveryConfig = service.registerConfig(GiftDeliveryConfig.class, "newYear.giftDelivery");
        snowflakesConfig = service.registerConfig(SnowflakesConfig.class, "newYear.snowflakes");
        elfConfig = service.registerConfig(ElfConfig.class, "newYear.elf");
//        santaEventConfig = service.registerConfig(SantaEventConfig.class, "newYear.santaEvent");
        santaEventConfig = new ConfigSupplier<SantaEventConfig>() {
            @Override
            public SantaEventConfig get() {
                return new SantaEventConfig();
            }

            @Override
            public void onReload(Consumer<SantaEventConfig> oldConfig, Consumer<SantaEventConfig> newConfig) {

            }
        };
        friendBoostConfig = service.registerConfig(FriendBoostConfig.class, "newYear.friendBoost");
        fortuneWheelConfig = service.registerConfig(FortuneWheelConfig.class, "newYear.fortuneWheel");
        menuThemeConfig = service.registerConfig(MenuThemeConfig.class, "newYear.menuTheme");
        patronConfig = service.registerConfig(PatronConfig.class, "newYear.patron");
        catConfig = service.registerConfig(CatConfig.class, "newYear.cats");
        soundConfig = service.registerConfig(NewYearSoundConfig.class, "newYear.sounds");
    }
}
