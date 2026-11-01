package dev.jhonnik.newyear.command;

import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.paint.config.PaintDefinition;
import dev.jhonnik.newyear.paper.config.PaperDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tree.wood.config.WoodDefinition;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperDefinition;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
public final class GiveResourceCommand extends BukkitCommand {

    private final GameObjectService gameObjectService;
    private final SimulatorPlayerService<NewYearPlayer> playerService;
    private final StringArgument targetArgument = StringArgument.builder()
            .name("target")
            .tabCompleter((sender, input) -> Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> matches(name, input))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList())
            .build();
    private final StringArgument resourceArgument;
    private final StringArgument amountArgument = StringArgument.builder()
            .name("amount")
            .tabCompleter((sender, input) -> List.of("1", "10", "100", "1000", "10000").stream()
                    .filter(amount -> matches(amount, input))
                    .toList())
            .build();

    public GiveResourceCommand(GameObjectService gameObjectService,
                            SimulatorPlayerService<NewYearPlayer> playerService) {
        super("giveresource");
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        resourceArgument = StringArgument.builder()
                .name("resource")
                .tabCompleter((sender, input) -> definitions().stream()
                        .map(GameObjectDefinition::getName)
                        .filter(name -> matches(name, input))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList())
                .build();
        setPermission("simulator.resource.give");
        setArguments(targetArgument, resourceArgument, amountArgument);
    }

    private List<GameObjectDefinition<? extends NewYearResourceObject>> definitions() {
        List<GameObjectDefinition<? extends NewYearResourceObject>> result = new ArrayList<>();
        result.addAll(gameObjectService.getAllDefinitions(WoodDefinition.class));
        result.addAll(gameObjectService.getAllDefinitions(FlowerDefinition.class));
        result.addAll(gameObjectService.getAllDefinitions(PaintDefinition.class));
        result.addAll(gameObjectService.getAllDefinitions(PaperDefinition.class));
        result.addAll(gameObjectService.getAllDefinitions(WrappingPaperDefinition.class));
        return result;
    }

    private static boolean matches(String value, String input) {
        return value.toLowerCase(Locale.ROOT)
                .startsWith(input == null ? "" : input.toLowerCase(Locale.ROOT));
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player target = Bukkit.getPlayerExact(execution.getArgumentValue(targetArgument));
        if (target == null) {
            execution.getSender().sendMessage("§cИгрок должен находиться на этом сервере.");
            return;
        }
        NewYearPlayer player = target.getBungeePlayer();
        if (player == null || !player.isModsLoaded()) {
            execution.getSender().sendMessage("§cДанные игрока ещё не загружены.");
            return;
        }
        String resourceName = execution.getArgumentValue(resourceArgument);
        var definition = definitions().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(resourceName))
                .findFirst().orElse(null);
        if (definition == null) {
            execution.getSender().sendMessage("§cНеизвестный ресурс. Выберите ID через Tab.");
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(execution.getArgumentValue(amountArgument));
        } catch (NumberFormatException exception) {
            execution.getSender().sendMessage("§cКоличество должно быть целым числом от 1 до " + Long.MAX_VALUE + ".");
            return;
        }
        if (amount <= 0) {
            execution.getSender().sendMessage("§cКоличество должно быть больше нуля.");
            return;
        }
        NewYearResourceObject resource = gameObjectService.create(definition, player);
        resource.setQuantity(new BigNumber(amount));
        if (!playerService.addItem(player, resource)) {
            execution.getSender().sendMessage("§cВ инвентаре игрока недостаточно места.");
            return;
        }
        log.info("Granted resource. playerId={}, resource={}, amount={}", player.getId(), resource.getName(), amount);
        execution.getSender().sendMessage("§aИгроку " + target.getName() + " выдано: " + resource.getDisplayName() + " §ax" + amount + ".");
        target.sendMessage("§aВы получили: " + resource.getDisplayName() + " §ax" + amount + ".");
    }
}
