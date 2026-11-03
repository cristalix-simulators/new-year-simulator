package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class GiveRandomGiftCommand extends BukkitCommand {

    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;

    public GiveRandomGiftCommand(GameObjectService gameObjectService, NewYearPlayerService playerService) {
        super("givegift");

        this.gameObjectService = gameObjectService;
        this.playerService = playerService;

        setPermission("simulator.gift.give");
        setAllowedExecutors(CommandExecutorType.PLAYER);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player bukkitPlayer = execution.getSender().getPlayer();
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            return;
        }

        List<GiftDefinition> definitions = new ArrayList<>(gameObjectService.getAllDefinitions(GiftDefinition.class));

        if (definitions.isEmpty()) {
            bukkitPlayer.sendMessage("§cВ конфиге нет доступных подарков.");
            return;
        }

        GiftDefinition definition = definitions.get(ThreadLocalRandom.current().nextInt(definitions.size()));

        Gift gift = gameObjectService.create(definition);

        if (!playerService.addItem(player, gift)) {
            bukkitPlayer.sendMessage("§cИнвентарь подарков заполнен.");
            return;
        }

        bukkitPlayer.sendMessage(
                "§aВ инвентарь добавлен подарок: "
                        + gift.getDisplayNameColor()
                        + gift.getDisplayName()
        );
    }
}
