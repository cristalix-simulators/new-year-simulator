package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.sound.NewYearSoundService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
public class ToyMachineService {

    private static final double INTERACTION_DISTANCE = 4.0;
    private static final double INTERACTION_DISTANCE_SQUARED = INTERACTION_DISTANCE * INTERACTION_DISTANCE;

    private final NewYearSoundService sounds;

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<ToyMachineConfig> config;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final VisualObjectService visualObjectService;

    private final Map<UUID, ToyMachine> machinesById = new HashMap<>();

    public ToyMachineService(
            SimulatorWorldService worldService,
            ConfigSupplier<ToyMachineConfig> config,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            VisualObjectService visualObjectService,
            NewYearSoundService sounds
    ) {
        this.worldService = worldService;
        this.config = config;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.visualObjectService = visualObjectService;
        this.sounds = sounds;
    }

    public void register() {
        List<ToyMachineVisualObject> visuals = new ArrayList<>();

        for (ToyMachineDefinition definition : config.get().getToyMachines()) {
            Location location = worldService.requireLocation(definition.getPoint());
            log.info(
                    "Toy machine {} ({}) -> world={}, x={}, y={}, z={}",
                    definition.getName(),
                    definition.getPoint(),
                    location.getWorld().getName(),
                    location.getX(),
                    location.getY(),
                    location.getZ()
            );

            ToyMachineVisualObject visual = new ToyMachineVisualObject(location, definition);
            ToyMachine toyMachine = new ToyMachine(definition, visual);

            ToyMachine previous = machinesById.putIfAbsent(visual.getId(), toyMachine);

            if (previous != null) {
                throw new IllegalStateException("Duplicate toy machine visual id: " + visual.getId());
            }

            visuals.add(visual);
        }

        visualObjectService.addVisualObjects(visuals);
    }

    public void claim(NewYearPlayer player, UUID machineId) {
        ToyMachine toyMachine = machinesById.get(machineId);

        if (toyMachine == null) return;

        if (!isNearToyMachine(player, toyMachine)) return;

        ToyMachineDefinition machineDefinition = toyMachine.definition();
        String productId = machineDefinition.getDonateProductId();

        if (productId != null && !productId.isBlank() && !player.hasPerk(productId)) {
            NotificationService.fail(
                    player,
                    "§cДоступ к автомату не куплен. Нажмите ПКМ для покупки"
            );
            return;
        }

        long now = System.currentTimeMillis();

        long cooldownEndsAt = player.getToyMachineCooldownEndsAt()
                .getOrDefault(machineDefinition.getName(), 0L);

        if (now < cooldownEndsAt) {
            long remainingMillis = cooldownEndsAt - now;

            NotificationService.fail(
                    player,
                    "§cАвтомат будет готов через §f%s",
                    TimeUtils.formatDurationPrecise(
                            TimeUnit.MILLISECONDS,
                            remainingMillis,
                            1
                    )
            );
            return;
        }

        String worldId = worldService.requireWorld(toyMachine.visual().getLocation().getWorld()).getId();

        Optional<Toy> randomToy = createRandomToy(player, worldId);

        if (randomToy.isEmpty()) {
            NotificationService.fail(
                    player,
                    "§cВ этой локации нет доступных игрушек"
            );
            return;
        }

        Toy toy = randomToy.get();
        toy.setLevel(machineDefinition.getLevel());

        if (!playerService.addItem(player, toy)) {
            return;
        }

        long nextAvailableAt = now + machineDefinition.getCooldown().toMillis();

        player.getToyMachineCooldownEndsAt().put(machineDefinition.getName(), nextAvailableAt);
        visualObjectService.updateViewers(player, toyMachine.visual());

        Player bukkitPlayer = player.getPlayer();
        sounds.play(
                bukkitPlayer,
                "success",
                0.35f,
                1.0f
        );

        String stats = String.join("\n", toy.getExtraDescription());
        String coloredName = toy.getRarity().getTextColor() + toy.getDisplayName() + "§r";
        NotificationService.success(
                player,
                "§aВы получили игрушку: %s\n%s",
                coloredName,
                stats
        );
    }

    public void refreshViews(NewYearPlayer player) {
        for (ToyMachine machine : machinesById.values()) {
            visualObjectService.updateViewers(player, machine.visual());
        }
    }

    private Optional<Toy> createRandomToy(NewYearPlayer player, String worldId) {
        List<ToyDefinition> definitions = gameObjectService.getAllDefinitions(ToyDefinition.class).stream()
                .filter(definition -> worldId.equals(definition.getWorldId()))
                .toList();

        if (definitions.isEmpty()) {
            return Optional.empty();
        }


        ToyDefinition definition = definitions.get(ThreadLocalRandom.current().nextInt(definitions.size()));

        return Optional.of(gameObjectService.create(definition, player));
    }

    private boolean isNearToyMachine(NewYearPlayer simulatorPlayer, ToyMachine machine) {
        Player player = simulatorPlayer.getPlayer();

        if (player == null || !player.isOnline()) {
            return false;
        }

        Location playerLocation = player.getLocation();
        Location machineLocation = machine.visual().getLocation();

        if (machineLocation.getWorld() == null || !machineLocation.getWorld().equals(playerLocation.getWorld())) {
            return false;
        }

        double deltaX = playerLocation.getX() - machineLocation.getX();
        double deltaY = playerLocation.getY() - machineLocation.getY();
        double deltaZ = playerLocation.getZ() - machineLocation.getZ();

        return deltaX * deltaX + deltaY * deltaY + deltaZ * deltaZ <= INTERACTION_DISTANCE_SQUARED;
    }

    public void destroy() {
        visualObjectService.removeVisualObjects(
                machinesById.values().stream()
                        .map(ToyMachine::visual)
                        .toList()
        );

        machinesById.clear();
    }
}
