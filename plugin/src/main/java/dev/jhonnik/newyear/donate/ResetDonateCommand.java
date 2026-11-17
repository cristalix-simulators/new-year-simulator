package dev.jhonnik.newyear.donate;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.ElfSimulationService;
import dev.jhonnik.newyear.elf.ElfWorkforceService;
import dev.jhonnik.newyear.elf.menu.ElfMenuUpdateService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.toy.machine.ToyMachineService;
import dev.matswuuu.simulator.donate.DonateService;
import dev.matswuuu.simulator.game.perk.PerkService;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.entity.Player;
import ru.cristalix.core.commander.BukkitCommand;
import ru.cristalix.core.commander.argument.StringArgument;
import ru.cristalix.core.commander.execution.BukkitCommandExecution;
import ru.cristalix.core.commander.type.CommandExecutorType;

import java.util.Locale;

public class ResetDonateCommand extends BukkitCommand {

    private final StringArgument idArgument;

    private final DonateService donateService;
    private final PerkService perkService;
    private final ElfSimulationService simulationService;
    private final ElfWorkforceService workforceService;
    private final ElfMenuUpdateService menuUpdateService;
    private final ToyMachineService machineService;
    private final ToolService toolService;
    private final ZoneToolService zoneToolService;

    public ResetDonateCommand(
            DonateService donateService,
            PerkService perkService,
            ElfSimulationService simulationService,
            ElfWorkforceService workforceService,
            ElfMenuUpdateService menuUpdateService,
            ToyMachineService machineService,
            ToolService toolService,
            ZoneToolService zoneToolService
    ) {
        super("reset-donate");

        this.donateService = donateService;
        this.perkService = perkService;
        this.simulationService = simulationService;
        this.workforceService = workforceService;
        this.menuUpdateService = menuUpdateService;
        this.machineService = machineService;
        this.toolService = toolService;
        this.zoneToolService = zoneToolService;

        this.idArgument = StringArgument.builder()
                .name("id")
                .tabCompleter((sender, input) -> {
                    String prefix = input == null ? "" : input.toLowerCase(Locale.ROOT);

                    return this.donateService.getProductIds().stream()
                            .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(prefix))
                            .toList();
                })
                .build();

        setPermission("simulator.donate.reset");
        setAllowedExecutors(CommandExecutorType.PLAYER);
        setArguments(idArgument);
    }

    @Override
    protected void onHandle(BukkitCommandExecution execution) {
        Player bukkitPlayer = execution.getSender().getPlayer();
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null) {
            bukkitPlayer.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.COMMON_PLAYER_DATA_NOT_LOADED)});
            return;
        }

        String id = execution.getArgumentValue(idArgument);

        if (donateService.getProduct(id).isEmpty()) {
            bukkitPlayer.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.DONATE_RESET_DONATE_COMMAND_NOT_FOUND, id))});
            return;
        }

        boolean hasTool = player.hasTool(id);
        boolean purchased = player.getPurchasedDonate()
                .getOrDefault(id, 0) > 0;

        if (!purchased && !hasTool) {
            bukkitPlayer.sendMessage(new BaseComponent[]{new TranslatableComponent(NewYearI18n.DONATE_RESET_DONATE_COMMAND_NOT_PURCHASED)});
            return;
        }

        simulationService.process(player, System.currentTimeMillis());

        player.getPurchasedDonate().remove(id);

        if (hasTool) {
            player.getTools().remove(id);
            player.getSelectedToolNames().values().removeIf(id::equals);

            toolService.initialize(player);
            zoneToolService.refreshTool(player);
        }

        perkService.initializePerks(player);
        workforceService.normalize(player);

        machineService.refreshViews(player);

        menuUpdateService.sendActionResult(
                player,
                true,
                SimulatorI18n.of(NewYearI18n.DONATE_RESET_DONATE_COMMAND_RESET, id)
        );

        bukkitPlayer.sendMessage(new BaseComponent[]{new TranslatableComponent(SimulatorI18n.of(NewYearI18n.DONATE_RESET_DONATE_COMMAND_RESET_WITH_RECORD, id))});
    }
}