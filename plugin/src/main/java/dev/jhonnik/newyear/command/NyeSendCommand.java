package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.AsyncUserArgument;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.realm.IRealmService;
import ru.cristalix.core.realm.RealmId;
import ru.cristalix.core.transfer.ITransferService;

import java.util.Locale;
import java.util.UUID;

@Slf4j
public final class NyeSendCommand extends BukkitCommand {

    private final IRealmService realmService;
    private final ITransferService transferService;

    private final AsyncUserArgument targetArgument =
            AsyncUserArgument.builder()
                    .name("nick")
                    .build();

    private final StringArgument realmArgument =
            StringArgument.builder()
                    .name("realm")
                    .build();

    public NyeSendCommand(IRealmService realmService, ITransferService transferService) {
        super("nyesend");

        this.realmService = realmService;
        this.transferService = transferService;

        setPermission("newyear.send");
        setArguments(targetArgument, realmArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        UUID playerId = execution.getArgumentValue(targetArgument);

        String realmInput = execution.getArgumentValue(realmArgument).trim().toUpperCase(Locale.ROOT);

        if (playerId == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_HISTORY_COMMAND_PLAYER_NOT_FOUND)});
            return;
        }

        if (realmService == null || transferService == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_SEND_COMMAND_SERVICE_UNAVAILABLE)});
            return;
        }

        RealmId targetRealm;

        try {
            targetRealm = RealmId.of(realmInput);
        } catch (IllegalArgumentException exception) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_SEND_COMMAND_INVALID_REALM)});
            return;
        }

        if (realmService.getRealmById(targetRealm) == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_SEND_COMMAND_REALM_NOT_FOUND, realmInput))});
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

            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_NYE_SEND_COMMAND_REQUEST_FAILED)});
            return;
        }

        log.info(
                "Player transfer requested. playerId={}, targetRealm={}",
                playerId,
                realmInput
        );

        execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_NYE_SEND_COMMAND_REQUEST_SENT, realmInput))});
    }
}
