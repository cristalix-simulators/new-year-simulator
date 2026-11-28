package dev.jhonnik.newyear.command;

import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.config.ArtifactDefinition;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.extern.slf4j.Slf4j;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Slf4j
public final class GiveArtifactCommand extends BukkitCommand {

    private final GameObjectService objects;
    private final NewYearPlayerService players;
    private final StringArgument targetArgument = StringArgument.builder()
            .name("target")
            .tabCompleter((sender, input) -> Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> matches(name, input))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .toList())
            .build();
    private final StringArgument artifactArgument;
    private final StringArgument amountArgument = StringArgument.builder()
            .name("amount")
            .required(false)
            .tabCompleter((sender, input) -> List.of("1", "5", "10", "50").stream()
                    .filter(amount -> matches(amount, input))
                    .toList())
            .build();

    public GiveArtifactCommand(
            GameObjectService objects,
            NewYearPlayerService players
    ) {
        super("giveartifact");
        this.objects = objects;
        this.players = players;
        artifactArgument = StringArgument.builder()
                .name("artifact")
                .tabCompleter((sender, input) -> Stream.concat(Stream.of("all"),
                                objects.getAllDefinitions(ArtifactDefinition.class).stream().map(ArtifactDefinition::getName))
                        .filter(name -> matches(name, input))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList())
                .build();
        setPermission("simulator.artifact.give");
        setArguments(targetArgument, artifactArgument, amountArgument);
    }

    private static boolean matches(String value, String input) {
        return value.toLowerCase(Locale.ROOT)
                .startsWith(input == null ? "" : input.toLowerCase(Locale.ROOT));
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        var sender = execution.getSender();
        Player target = Bukkit.getPlayerExact(execution.getArgumentValue(targetArgument));
        if (target == null) {
            sender.sendMessage(message(NewYearI18n.COMMON_PLAYER_MUST_BE_ON_SERVER));
            return;
        }
        NewYearPlayer player = target.getBungeePlayer();
        if (player == null || !player.isModsLoaded()) {
            sender.sendMessage(message(NewYearI18n.COMMON_PLAYER_DATA_NOT_LOADED));
            return;
        }
        String name = execution.getArgumentValue(artifactArgument);
        boolean all = "all".equalsIgnoreCase(name);
        String amountInput = execution.getArgumentValue(amountArgument);
        if (all && amountInput != null) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_USAGE));
            return;
        }
        List<ArtifactDefinition> definitions = objects.getAllDefinitions(ArtifactDefinition.class).stream()
                .filter(candidate -> all || candidate.getName().equalsIgnoreCase(name))
                .sorted(Comparator.comparing(ArtifactDefinition::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (definitions.isEmpty()) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_UNKNOWN));
            return;
        }
        int amount;
        try {
            amount = amountInput == null ? 1 : Integer.parseInt(amountInput);
        } catch (NumberFormatException exception) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_INVALID_AMOUNT));
            return;
        }
        if (amount < 1 || amount > 1000) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_AMOUNT_RANGE));
            return;
        }

        int granted = 0;
        grant:
        for (ArtifactDefinition definition : definitions) {
            for (int i = 0; i < amount; i++) {
                Artifact artifact = objects.create(definition, player);
                if (!players.addItem(player, artifact)) {
                    break grant;
                }
                granted++;
            }
        }
        if (granted == 0) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_NO_SPACE));
            return;
        }
        int requested = all ? definitions.size() : amount;
        String displayName = all ? NewYearI18n.ARTIFACT_COMMAND_ALL : definitions.getFirst().getDisplayName();
        log.info("Granted artifacts. sender={}, playerId={}, artifact={}, requested={}, granted={}",
                sender.getPlayer() == null ? "console" : sender.getPlayer().getName(),
                player.getId(), name, requested, granted);
        sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_GIVEN, target.getName(), displayName, granted));
        target.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_RECEIVED, displayName, granted));
        if (granted < requested) {
            sender.sendMessage(message(NewYearI18n.ARTIFACT_COMMAND_PARTIAL, granted, requested));
        }
    }

    private static BaseComponent[] message(String key, Object... args) {
        return new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(key, args))};
    }
}
