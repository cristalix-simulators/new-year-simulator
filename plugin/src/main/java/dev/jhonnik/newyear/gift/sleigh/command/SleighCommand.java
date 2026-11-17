package dev.jhonnik.newyear.gift.sleigh.command;

import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public final class SleighCommand extends BukkitCommand {

    private final SleighService service;

    public SleighCommand(SleighService service) {
        super("sleigh");
        this.service = service;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        NewYearPlayer player = execution.getSender().getPlayer().getBungeePlayer();
        if (player != null) {
            service.open(player);
        }
    }
}
