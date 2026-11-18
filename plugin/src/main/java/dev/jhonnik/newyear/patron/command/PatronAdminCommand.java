package dev.jhonnik.newyear.patron.command;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.patron.PatronService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.menu.exception.MenuException;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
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
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_USAGE_ACTIONS)});
            return;
        }

        Player target = Bukkit.getPlayerExact(targetName);

        if (target == null) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMON_PLAYER_MUST_BE_ON_SERVER)});
            return;
        }

        NewYearPlayer player = target.getBungeePlayer();

        if (player == null || !player.isModsLoaded()) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMON_PLAYER_DATA_NOT_LOADED)});
            return;
        }

        try {
            if ("keys".equalsIgnoreCase(action)) {
                if (amountInput == null || amountInput.isBlank()) {
                    execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_USAGE_KEYS)});
                    return;
                }

                long amount = Long.parseLong(amountInput);

                patronService.grantKeys(player, amount);

                execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_KEYS_GIVEN, target.getName(), amount))});

                return;
            }

            if (amountInput != null && !amountInput.isBlank()) {
                execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_USAGE_QUEST_SLOT)});
                return;
            }

            patronService.unlockQuestSlot(player);

            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_QUEST_SLOT_OPENED, target.getName()))});
        } catch (NumberFormatException exception) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_AMOUNT_MUST_BE_INTEGER)});
        } catch (MenuException exception) {
            String message = exception.getMessage();
            if (message != null && message.startsWith("i18n.")) {
                TranslatableComponent component = new TranslatableComponent(message);
                component.setColor(ChatColor.RED);
                execution.getSender().sendMessage(new BaseComponent[]{component});
            } else {
                execution.getSender().sendMessage("§c" + message);
            }
        } catch (ArithmeticException exception) {
            execution.getSender().sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.PATRON_PATRON_ADMIN_COMMAND_TOO_MANY_KEYS)});
        }
    }
}