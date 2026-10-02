package dev.jhonnik.newyear.rebirth;

import dev.jhonnik.newyear.player.NewYearPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.List;
import java.util.Locale;

public class SetRebirthCommand extends BukkitCommand {

    private final StringArgument targetArgument = StringArgument.builder()
            .name("target")
            .tabCompleter((sender, input) -> {
                String prefix = input == null ? "" : input.toLowerCase(Locale.ROOT);

                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(prefix))
                        .toList();
            })
            .build();

    private final StringArgument amountArgument = StringArgument.builder()
            .name("amount")
            .tabCompleter((sender, input) -> {
                String prefix = input == null ? "" : input;

                return List.of("0", "1", "2", "3", "5", "10").stream()
                        .filter(amount -> amount.startsWith(prefix))
                        .toList();
            })
            .build();

    public SetRebirthCommand() {
        super("setrebirth");

        setPermission("simulator.rebirth.set");
        setArguments(targetArgument, amountArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String targetName = execution.getArgumentValue(targetArgument);
        String amountInput = execution.getArgumentValue(amountArgument);

        int amount;

        try {
            amount = Integer.parseInt(amountInput);
        } catch (NumberFormatException exception) {
            execution.getSender().sendMessage("§cКоличество перерождений должно быть целым числом.");
            return;
        }

        if (amount < 0) {
            execution.getSender().sendMessage("§cКоличество перерождений не может быть отрицательным.");
            return;
        }

        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            execution.getSender().sendMessage("§cИгрок должен находиться на этом сервере.");
            return;
        }

        NewYearPlayer player = target.getBungeePlayer();

        if (player == null) {
            execution.getSender().sendMessage("§cДанные игрока ещё не загружены.");
            return;
        }

        int previous = player.getRebirth();

        player.setRebirth(amount);
        player.invalidateStatCache();

        execution.getSender().sendMessage(
                "§aПерерождения игрока " + target.getName() + ": " + previous + " → " + amount
        );

        target.sendMessage("§aВаше количество перерождений изменено: " + previous + " → " + amount);
    }
}
