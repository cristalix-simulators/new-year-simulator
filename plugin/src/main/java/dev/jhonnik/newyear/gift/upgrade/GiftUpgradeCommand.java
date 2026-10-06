package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.player.NewYearPlayer;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

public final class GiftUpgradeCommand extends BukkitCommand {

    private final GiftUpgradeService service;

    public GiftUpgradeCommand(GiftUpgradeService service) {
        super("giftupgrade");
        this.service = service;
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player bukkitPlayer = execution.getSender().getPlayer();
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player != null) {
            service.open(player);
        }
    }
}