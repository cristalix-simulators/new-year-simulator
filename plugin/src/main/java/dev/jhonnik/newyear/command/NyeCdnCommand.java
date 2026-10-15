package dev.jhonnik.newyear.command;

import lombok.extern.slf4j.Slf4j;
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
            execution.getSender().sendMessage("§cСервис сброса CDN-кэша не зарегистрирован.");
            return;
        }

        execution.getSender().sendMessage("§7Отправляем запрос на сброс CDN-кэша...");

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

                            execution.getSender().sendMessage("§cНе удалось сбросить CDN-кэш");
                            return;
                        }

                        if (result == null) {
                            execution.getSender().sendMessage("§cСервис вернул пустой ответ.");
                            return;
                        }

                        if (!result.isSuccess()) {
                            execution.getSender().sendMessage("§cКэш не сброшен: " + result.getErrorMessage());
                            return;
                        }

                        log.info("CDN cache purge accepted. url={}", url);

                        execution.getSender().sendMessage("§aЗапрос принят. Обновление CDN обычно занимает до минуты.");
                    }, MinecraftServer.SERVER::postToMainThread);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to request CDN cache purge. url={}",
                    url,
                    exception
            );

            execution.getSender().sendMessage("§cНе удалось отправить запрос на сброс CDN-кэша.");
        }
    }

    private void sendHelp(BukkitCommandExecution execution) {
        var sender = execution.getSender();

        sender.sendMessage("§6§lCDN-кэш §8— §f/nyecdn");
        sender.sendMessage("§7Сброс кэша файла или папки после обновления ресурсов.");
        sender.sendMessage("");

        sender.sendMessage("§e/nyecdn <ссылка>");
        sender.sendMessage("§7Полная HTTP/HTTPS-ссылка на ресурс.");

        sender.sendMessage("§e/nyecdn <путь>");
        sender.sendMessage("§7Путь относительно:");
        sender.sendMessage("§f" + BASE_URL);

        sender.sendMessage("§e/nyecdn .");
        sender.sendMessage("§7Сброс всей папки nye-dev.");

        sender.sendMessage("");
        sender.sendMessage("§6Примеры:");
        sender.sendMessage("§f/nyecdn textures/gift.png");
        sender.sendMessage("§f/nyecdn textures/");
        sender.sendMessage("§f/nyecdn " + BASE_URL + "textures/gift.png");

        sender.sendMessage("");
        sender.sendMessage("§7Для папки обязательно укажите §f/ §7в конце.");
        sender.sendMessage("§7Сброс CDN обычно занимает до минуты.");
        sender.sendMessage("§7Уже загруженные ресурсы клиента не перезагружаются.");
    }
}