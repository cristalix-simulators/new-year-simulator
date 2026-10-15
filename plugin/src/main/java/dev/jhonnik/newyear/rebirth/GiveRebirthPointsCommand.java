package dev.jhonnik.newyear.rebirth;

import dev.jhonnik.newyear.player.NewYearPlayer;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.List;
import java.util.Locale;

@Slf4j
public final class GiveRebirthPointsCommand extends BukkitCommand {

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

                return List.of("1", "5", "10", "25", "100").stream()
                        .filter(amount -> amount.startsWith(prefix))
                        .toList();
            })
            .build();

    public GiveRebirthPointsCommand() {
        super("giverebirthpoints");

        setPermission("simulator.rebirth.points.give");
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
            execution.getSender().sendMessage(
                    "§cКоличество поинтов должно быть целым числом."
            );
            return;
        }

        if (amount <= 0) {
            execution.getSender().sendMessage(
                    "§cКоличество поинтов должно быть больше нуля."
            );
            return;
        }

        Player target = Bukkit.getPlayerExact(targetName);

        if (target == null) {
            execution.getSender().sendMessage(
                    "§cИгрок должен находиться на этом сервере."
            );
            return;
        }

        NewYearPlayer player = target.getBungeePlayer();

        if (player == null) {
            execution.getSender().sendMessage(
                    "§cДанные игрока ещё не загружены."
            );
            return;
        }

        int previous = player.getRebirthPoints();
        int updated;

        try {
            updated = Math.addExact(previous, amount);
        } catch (ArithmeticException exception) {
            execution.getSender().sendMessage(
                    "§cПревышено максимальное количество поинтов."
            );
            return;
        }

        player.setRebirthPoints(updated);

        log.info(
                "Granted rebirth points. playerId={}, amount={}, previousPoints={}, updatedPoints={}",
                player.getId(),
                amount,
                previous,
                updated
        );

        execution.getSender().sendMessage(
                "§aИгроку " + target.getName() + " выдано " + amount + " поинтов. Всего: " + updated
        );

        target.sendMessage(
                "§aВы получили §e" + amount + " §aпоинтов перерождения. Всего: §e" + updated
        );
    }
}