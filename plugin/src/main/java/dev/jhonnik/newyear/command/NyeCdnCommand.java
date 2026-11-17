package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import net.minecraft.server.v1_12_R1.MinecraftServer;
import ru.cristalix.core.cdncache.ICdnCacheService;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.concurrent.TimeUnit;

@Slf4j
public final class NyeCdnCommand extends BukkitCommand {

    private static final String BASE_URL = "https://rustorage.c7x.dev/matswuuu/simulators/nye-dev/";

    private final ICdnCacheService cdnCacheService;

    private final StringArgument urlArgument =
            StringArgument.builder()
                    .name("url|path|help")
                    .required(false)
                    .build();

    public NyeCdnCommand(ICdnCacheService cdnCacheService) {
        super("nyecdn");

        this.cdnCacheService = cdnCacheService;

        setPermission("newyear.cdn.purge");
        setArguments(urlArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String input = execution.getArgumentValue(urlArgument);

        if (input == null || input.isBlank() || input.equalsIgnoreCase("help") || input.equals("?")) {
            sendHelp(execution);
            return;
        }

        input = input.trim();

        String url;

        if (input.regionMatches(true, 0, "https://", 0, 8)
                || input.regionMatches(true, 0, "http://", 0, 7)) {
            url = input;
        } else {
            String path = input.replaceFirst("^/+", "");

            url = path.equals(".") ? BASE_URL : BASE_URL + path;
        }

        if (cdnCacheService == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_SERVICE_MISSING)});
            return;
        }

        execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_SENDING)});

        try {
            cdnCacheService.purge(url)
                    .orTimeout(10, TimeUnit.SECONDS)
                    .whenCompleteAsync((result, error) -> {
                        if (error != null) {
                            log.error(
                                    "Failed to purge CDN cache. url={}",
                                    url,
                                    error
                            );

                            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_RESET_FAILED)});
                            return;
                        }

                        if (result == null) {
                            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_EMPTY_RESPONSE)});
                            return;
                        }

                        if (!result.isSuccess()) {
                            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_CDN_COMMAND_NOT_RESET, result.getErrorMessage()))});
                            return;
                        }

                        log.info("CDN cache purge accepted. url={}", url);

                        execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_ACCEPTED)});
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to request CDN cache purge. url={}",
                    url,
                    exception
            );

            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_REQUEST_FAILED)});
        }
    }

    private void sendHelp(BukkitCommandExecution execution) {
        var sender = execution.getSender();

        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_HEADER)});
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_DESCRIPTION)});
        sender.sendMessage("");

        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_USAGE_URL)});
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_URL)});

        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_USAGE_PATH)});
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_PATH)});
        sender.sendMessage("§f" + BASE_URL);

        sender.sendMessage("§e/nyecdn .");
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_WHOLE_FOLDER)});

        sender.sendMessage("");
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_EXAMPLES)});
        sender.sendMessage("§f/nyecdn textures/gift.png");
        sender.sendMessage("§f/nyecdn textures/");
        sender.sendMessage("§f/nyecdn " + BASE_URL + "textures/gift.png");

        sender.sendMessage("");
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_FOLDER_SLASH)});
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_DURATION)});
        sender.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_CDN_COMMAND_HELP_CLIENT_CACHE)});
    }
}