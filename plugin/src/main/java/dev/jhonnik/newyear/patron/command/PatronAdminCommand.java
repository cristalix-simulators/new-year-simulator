package dev.jhonnik.newyear.patron.command;

import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.menu.exception.MenuException;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.List;
import java.util.Locale;

public final class PatronAdminCommand extends BukkitCommand {

    private final PatronService patronService;

    private final StringArgument actionArgument = StringArgument.builder()
            .name("action")
            .tabCompleter((sender, input) -> {
                String prefix = input == null ? "" : input.toLowerCase(Locale.ROOT);

                return List.of("keys", "quest-slot").stream()
                        .filter(action -> action.startsWith(prefix))
                        .toList();
            })
            .build();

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
            .required(false)
            .build();

    public PatronAdminCommand(PatronService patronService) {
        super("patronadmin");

        this.patronService = patronService;

        setPermission("newyear.patron.admin");
        setArguments(actionArgument, targetArgument, amountArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        String action = execution.getArgumentValue(actionArgument);
        String targetName = execution.getArgumentValue(targetArgument);
        String amountInput = execution.getArgumentValue(amountArgument);

        if (!"keys".equalsIgnoreCase(action) && !"quest-slot".equalsIgnoreCase(action)) {
            execution.getSender().sendMessage("§cДействия: keys, quest-slot.");
            return;
        }

        Player target = Bukkit.getPlayerExact(targetName);

        if (target == null) {
            execution.getSender().sendMessage("§cИгрок должен находиться на этом сервере.");
            return;
        }

        NewYearPlayer player = target.getBungeePlayer();

        if (player == null || !player.isModsLoaded()) {
            execution.getSender().sendMessage("§cДанные игрока ещё не загружены.");
            return;
        }

        try {
            if ("keys".equalsIgnoreCase(action)) {
                if (amountInput == null || amountInput.isBlank()) {
                    execution.getSender().sendMessage("§c/patronadmin keys <игрок> <количество>");
                    return;
                }

                long amount = Long.parseLong(amountInput);

                patronService.grantKeys(player, amount);

                execution.getSender().sendMessage("§aИгроку " + target.getName() + " выдано ключей: " + amount);

                return;
            }

            if (amountInput != null && !amountInput.isBlank()) {
                execution.getSender().sendMessage("§c/patronadmin quest-slot <игрок>");
                return;
            }

            patronService.unlockQuestSlot(player);

            execution.getSender().sendMessage("§aКвестовый слот игрока " + target.getName() + " открыт.");
        } catch (NumberFormatException exception) {
            execution.getSender().sendMessage("§cКоличество должно быть целым числом.");
        } catch (MenuException exception) {
            execution.getSender().sendMessage("§c" + exception.getMessage());
        } catch (ArithmeticException exception) {
            execution.getSender().sendMessage("§cСлишком большое количество ключей.");
        }
    }
}