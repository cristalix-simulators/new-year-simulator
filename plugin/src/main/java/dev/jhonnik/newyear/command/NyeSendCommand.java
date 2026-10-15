package dev.jhonnik.newyear.command;

import lombok.extern.slf4j.Slf4j;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.transfer.ITransferService;

import java.util.Locale;
import java.util.UUID;

@Slf4j
public final class NyeSendCommand extends BukkitCommand {

    private final ITransferService transferService;

    private final AsyncUserArgument targetArgument =
            AsyncUserArgument.builder()
                    .name("nick")
                    .build();

    private final StringArgument realmArgument =
            StringArgument.builder()
                    .name("realm")
                    .build();

    public NyeSendCommand(ITransferService transferService) {
        super("nyesend");

        this.transferService = transferService;

        setPermission("newyear.send");
        setArguments(targetArgument, realmArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        UUID playerId = execution.getArgumentValue(targetArgument);

        String realmInput = execution.getArgumentValue(realmArgument).trim().toUpperCase(Locale.ROOT);

        if (playerId == null) {
            execution.getSender().sendMessage("§cИгрок не найден.");
            return;
        }

        if (!realmInput.matches("[A-Z0-9_]+-[0-9]+")) {
            execution.getSender().sendMessage("§cУкажите реалм в формате NYE-1.");
            return;
        }

        RealmId targetRealm;

        try {
            targetRealm = RealmId.of(realmInput);
        } catch (IllegalArgumentException exception) {
            execution.getSender().sendMessage("§cНекорректный идентификатор реалма.");
            return;
        }

        if (transferService == null) {
            execution.getSender().sendMessage("§cСервис перевода игроков недоступен.");
            return;
        }

        try {
            transferService.transfer(playerId, targetRealm);
        } catch (RuntimeException exception) {
            log.error(
                    "Failed to request player transfer. playerId={}, targetRealm={}",
                    playerId,
                    realmInput,
                    exception
            );

            execution.getSender().sendMessage("§cНе удалось отправить запрос на перевод.");
            return;
        }

        log.info(
                "Player transfer requested. playerId={}, targetRealm={}",
                playerId,
                realmInput
        );

        execution.getSender().sendMessage("§aЗапрос на перевод отправлен. Реалм: §e" + realmInput);
    }
}