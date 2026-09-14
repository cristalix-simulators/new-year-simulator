package dev.jhonnik.newyear.config;

import dev.jhonnik.newyear.chat.config.ChatConfig;
import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.tool.config.FlowerToolConfig;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.tool.config.ToolConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.config.ConfigurationService;
import dev.matswuuu.simulator.config.ConfigModule;
import lombok.Getter;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.function.Predicate;

@Getter
public final class NewYearConfigModule extends ConfigModule {

    private static final PathMatcher ROOT_CONFIG_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:git/*/*.{yml,yaml,json}");

    private static final PathMatcher NEW_YEAR_CONFIG_MATCHER =
            FileSystems.getDefault().getPathMatcher("glob:**/new-year/**");

    private ConfigSupplier<ChatConfig> chatConfig;
    private ConfigSupplier<FlowerConfig> flowerConfig;
    private ConfigSupplier<GiftConfig> giftConfig;
    private ConfigSupplier<ToolConfig> toolConfig;
    private ConfigSupplier<FlowerToolConfig> flowerToolConfig;

    public NewYearConfigModule(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    public Predicate<Path> getConfigFilter() {
        return path -> ROOT_CONFIG_MATCHER.matches(path) || NEW_YEAR_CONFIG_MATCHER.matches(path);
    }

    @Override
    protected void registerConfigs(ConfigurationService service) {
        super.registerConfigs(service);
        chatConfig = service.registerConfig(ChatConfig.class, "newYear.chat");
        flowerConfig = service.registerConfig(FlowerConfig.class, "newYear.flower");
        giftConfig = service.registerConfig(GiftConfig.class, "newYear.gift");
        toolConfig = service.registerConfig(ToolConfig.class, "newYear.tool");
        flowerToolConfig = service.registerConfig(FlowerToolConfig.class, "newYear.flowerTool");
    }
}
