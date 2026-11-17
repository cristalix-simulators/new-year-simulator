package dev.jhonnik.newyear.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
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
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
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
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMON_PLAYER_MUST_BE_ON_SERVER)});
            return;
        }
        NewYearPlayer player = target.getBungeePlayer();
        if (player == null || !player.isModsLoaded()) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMON_PLAYER_DATA_NOT_LOADED)});
            return;
        }
        String resourceName = execution.getArgumentValue(resourceArgument);
        var definition = definitions().stream()
                .filter(candidate -> candidate.getName().equalsIgnoreCase(resourceName))
                .findFirst().orElse(null);
        if (definition == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_UNKNOWN_RESOURCE)});
            return;
        }
        long amount;
        try {
            amount = Long.parseLong(execution.getArgumentValue(amountArgument));
        } catch (NumberFormatException exception) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_AMOUNT_RANGE, Long.MAX_VALUE))});
            return;
        }
        if (amount <= 0) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_AMOUNT_POSITIVE)});
            return;
        }
        NewYearResourceObject resource = gameObjectService.create(definition, player);
        resource.setQuantity(new BigNumber(amount));
        if (!playerService.addItem(player, resource)) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_NO_SPACE)});
            return;
        }
        log.info("Granted resource. playerId={}, resource={}, amount={}", player.getId(), resource.getName(), amount);
        execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_GIVEN_TO_PLAYER, target.getName(), resource.getDisplayName(), amount))});
        target.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.COMMAND_GIVE_RESOURCE_COMMAND_RECEIVED, resource.getDisplayName(), amount))});
    }
}
