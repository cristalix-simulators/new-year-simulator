package dev.jhonnik.newyear.snow;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.guide.requirement.GuideActionRequirement;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.snow.config.SnowMiningConfig;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.tree.TreeAttackPayload;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.jhonnik.newyear.util.VoxelRay;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.event.block.FakeBlockBreakEvent;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.guide.GuideService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.FakeMiningService;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public final class SnowMiningService implements Listener {

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<SnowMiningConfig> config;
    private final ZoneToolService zoneTools;
    private final NewYearStatService stats;
    private final GameObjectService gameObjects;
    private final MessageService messages;
    private final SnowflakeService snowflakes;
    private final FakeMiningService fakeMining;
    private final TreeAttackService attackInput;
    private final ArtifactService artifacts;
    private final GuideService guide;
    private final Map<UUID, SnowFocusPayload> sentFocus = new HashMap<>();
    private final Map<UUID, SnowArea> areas = new HashMap<>();
    private final Map<UUID, Map<UUID, SnowField>> fields = new HashMap<>();
    private SnowMiningConfig settings;

    public SnowMiningService(
            SimulatorWorldService worldService,
            ConfigSupplier<SnowMiningConfig> config,
            ZoneToolService zoneTools,
            NewYearStatService stats,
            GameObjectService gameObjects,
            MessageService messages,
            SnowflakeService snowflakes,
            FakeMiningService fakeMining,
            TreeAttackService attackInput,
            ArtifactService artifacts,
            GuideService guide
    ) {
        this.worldService = worldService;
        this.config = config;
        this.zoneTools = zoneTools;
        this.stats = stats;
        this.gameObjects = gameObjects;
        this.messages = messages;
        this.snowflakes = snowflakes;
        this.fakeMining = fakeMining;
        this.attackInput = attackInput;
        this.artifacts = artifacts;
        this.guide = guide;
        loadAreas();
    }

    private void loadAreas() {
        settings = config.get();
        for (SimulatorWorld world : worldService.getWorlds()) {
            var zone = world.getMap().getZone(settings.getZone()).orElse(null);
            if (zone == null) {
                continue;
            }
            List<Block> points = new ArrayList<>();
            zone.forEachBlock(block -> {
                if (isSpawnSurface(block)) {
                    points.add(block);
                }
            });
            if (points.isEmpty()) {
                log.warn("Snow mining zone has no spawn surfaces. world={}, zone={}", world.getId(), settings.getZone());
                continue;
            }
            areas.put(zone.getWorld().getUID(), new SnowArea(zone, points));
        }
        if (areas.isEmpty()) {
            log.warn("No snow mining areas loaded. zone={}", settings.getZone());
        }
    }

    private boolean isSpawnSurface(Block block) {
        return block.getY() > 0 && block.getType() == Material.AIR
                && block.getRelative(BlockFace.DOWN).getType().isSolid();
    }

    public void initializePlayer(NewYearPlayer player) {
        initializeFields(player, false);
    }

    private void initializeFields(NewYearPlayer player, boolean sendChanges) {
        Player bukkitPlayer = player.getPlayer();
        long now = System.currentTimeMillis();
        areas.forEach((worldId, area) -> {
            Player viewer = bukkitPlayer != null && worldId.equals(bukkitPlayer.getWorld().getUID())
                    ? bukkitPlayer : null;
            refillIfDue(viewer, player.getOrAddWorldData(worldId), area, getField(player, worldId), now, sendChanges);
        });
    }

    public void reload() {
        clear();
        loadAreas();
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null) {
                initializeFields(player, true);
            }
        }
    }

    public void tick() {
        if (areas.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            SnowArea area = areas.get(bukkitPlayer.getWorld().getUID());
            if (area == null) {
                fakeMining.updateControlledTarget(bukkitPlayer, null);
                updateFocus(bukkitPlayer, null);
                continue;
            }
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null) {
                tickPlayer(player, bukkitPlayer, area, now);
            }
        }
    }

    private void tickPlayer(NewYearPlayer player, Player bukkitPlayer, SnowArea area, long now) {
        UUID worldId = bukkitPlayer.getWorld().getUID();
        SnowField field = getField(player, worldId);
        CustomWorldData worldData = player.getOrAddWorldData(worldId);
        refillIfDue(bukkitPlayer, worldData, area, field, now, true);

        SnowPile target = area.zone().contains(bukkitPlayer) ? findTarget(bukkitPlayer, worldData, field) : null;
        boolean digging = target != null && attackInput.isAttacking(player.getId()) && hasShovel(player, bukkitPlayer);
        fakeMining.updateControlledTarget(bukkitPlayer, digging ? target.block : null);
        updateFocus(bukkitPlayer, target);
    }

    private void updateFocus(Player player, SnowPile pile) {
        UUID id = player.getUniqueId();
        if (pile == null) {
            if (sentFocus.remove(id) != null) {
                messages.send(player, SnowFocusPayload.CHANNEL, new SnowFocusPayload());
            }
            return;
        }

        SnowFocusPayload previous = sentFocus.get(id);
        if (previous != null && previous.getLayers() == pile.originalLayers
                && previous.getHealth() == pile.health && previous.getMaxHealth() == pile.maxHealth) {
            return;
        }
        SnowFocusPayload focus = new SnowFocusPayload(pile.originalLayers, pile.health, pile.maxHealth);
        sentFocus.put(id, focus);
        messages.send(player, SnowFocusPayload.CHANNEL, focus);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFakeBlockBreak(FakeBlockBreakEvent event) {
        Player bukkitPlayer = event.getPlayer();
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        UUID worldId = bukkitPlayer.getWorld().getUID();
        SnowArea area = areas.get(worldId);
        if (player == null || area == null) {
            return;
        }

        Map<UUID, SnowField> playerFields = fields.get(player.getId());
        SnowField field = playerFields == null ? null : playerFields.get(worldId);
        CustomBlockData block = event.getBlockData();
        SnowPile pile = field == null ? null : field.piles.get(block.getKey());
        CustomWorldData worldData = player.getWorldData(worldId).orElse(null);
        if (pile == null || pile.block != block || worldData == null) {
            return;
        }
        if (!attackInput.isAttacking(player.getId()) || !area.zone().contains(bukkitPlayer) || !hasShovel(player, bukkitPlayer)
                || findTarget(bukkitPlayer, worldData, field) != pile) {
            PlayerUtils.sendBlockChanges(bukkitPlayer, bukkitPlayer.getWorld(), List.of(block));
            return;
        }

        completeBreak(player, bukkitPlayer, worldData, field, pile);
        updateFocus(bukkitPlayer, pile.health > 0 ? pile : null);
    }

    private boolean hasShovel(NewYearPlayer player, Player bukkitPlayer) {
        Tool shovel = zoneTools.getActiveTool(player, settings.getToolCategory()).orElse(null);
        if (shovel == null || !(shovel.getDisplay() instanceof ItemDisplay display)) {
            return false;
        }
        ItemStack shovelItem = display.getItem();
        return shovelItem != null && shovelItem.isSimilar(bukkitPlayer.getInventory().getItemInMainHand());
    }

    private SnowField getField(NewYearPlayer player, UUID worldId) {
        return fields.computeIfAbsent(player.getId(), ignored -> new HashMap<>())
                .computeIfAbsent(worldId, ignored -> new SnowField());
    }

    private void refillIfDue(
            Player player, CustomWorldData worldData, SnowArea area, SnowField field, long now, boolean sendChanges
    ) {
        if (now < field.nextSpawnAt || field.piles.size() >= settings.getMaxActivePiles()) {
            return;
        }
        field.nextSpawnAt = now + settings.getRespawnDelay().toMillis();
        Location location = player == null ? null : player.getLocation();
        List<Block> points = area.points();
        List<CustomBlockData> changes = new ArrayList<>();
        int missing = settings.getMaxActivePiles() - field.piles.size();
        // A few random tries instead of checking the whole zone, a point that is still taken is simply skipped.
        for (int attempt = missing * 4 + 16; attempt > 0 && changes.size() < missing; attempt--) {
            Block point = points.get(ThreadLocalRandom.current().nextInt(points.size()));
            boolean occupied = location != null && point.getX() == location.getBlockX()
                    && point.getZ() == location.getBlockZ()
                    && Math.abs(point.getY() - location.getBlockY()) <= 1;
            if (occupied || worldData.getBlock(point.getBlockKey()).isPresent()) {
                continue;
            }
            int layers = ThreadLocalRandom.current().nextInt(settings.getMinLayers(), settings.getMaxLayers() + 1);
            CustomBlockData block = new SnowBlockData(point, layers);
            block.setHardness(settings.getHardness());
            SnowPile pile = new SnowPile(block, layers, settings.getHealthPerLayer());
            field.piles.put(block.getKey(), pile);
            worldData.addBlock(block);
            changes.add(block);
        }
        if (sendChanges && player != null) {
            PlayerUtils.sendBlockChanges(player, player.getWorld(), changes);
        }
    }

    @SuppressWarnings("deprecation")
    private SnowPile findTarget(Player player, CustomWorldData worldData, SnowField field) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();
        World world = player.getWorld();
        VoxelRay ray = new VoxelRay(eye.getX(), eye.getY(), eye.getZ(),
                direction.getX(), direction.getY(), direction.getZ(), settings.getReach());
        while (ray.next()) {
            int y = ray.getY();
            if (y < 0 || y >= world.getMaxHeight()) {
                return null;
            }
            long key = WorldUtils.getBlockKey(ray.getX(), y, ray.getZ());
            CustomBlockData override = worldData.getBlock(key).orElse(null);
            SnowPile pile = field.piles.get(key);
            if (pile != null && pile.block == override) {
                // A pile is lower than its block: the ray hits it only where it goes below the snow.
                double lowest = eye.getY() + direction.getY() * (direction.getY() < 0 ? ray.getExit() : ray.getEntry());
                if (lowest - y <= (1 + pile.block.getData()) / 8.0) {
                    return pile;
                }
                continue;
            }
            Material material = override == null
                    ? world.getBlockAt(ray.getX(), y, ray.getZ()).getType()
                    : Material.getMaterial(override.getTypeId());
            if (material == null || material.isSolid()) {
                return null;
            }
        }
        return null;
    }

    private void completeBreak(
            NewYearPlayer player, Player bukkitPlayer, CustomWorldData worldData, SnowField field, SnowPile pile
    ) {
        CustomBlockData block = pile.block;
        Location location = new Location(bukkitPlayer.getWorld(), block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
        pile.health--;
        messages.send(bukkitPlayer, TreeAttackPayload.HIT_FEEDBACK_CHANNEL, TreeAttackPayload.HIT_FEEDBACK);

        if (pile.health == 0) {
            field.piles.remove(block.getKey());
            if (field.piles.size() == settings.getMaxActivePiles() - 1) {
                field.nextSpawnAt = System.currentTimeMillis() + settings.getRespawnDelay().toMillis();
            }
            var restored = removeSnow(worldData, bukkitPlayer.getWorld(), block);
            if (restored != null) {
                PlayerUtils.sendBlockChanges(bukkitPlayer, bukkitPlayer.getWorld(), List.of(restored));
            }
            giveRewards(player, bukkitPlayer, pile.originalLayers);
            dropArtifact(player);
            bukkitPlayer.playSound(location, Sound.BLOCK_SNOW_BREAK, 0.8f, 1.0f);
            return;
        }

        // Keep the pile visible and give the next mining cycle a new overlay instance.
        pile.block = new SnowBlockData(block);
        worldData.addBlock(pile.block);
        PlayerUtils.sendBlockChanges(bukkitPlayer, bukkitPlayer.getWorld(), List.of(pile.block));
        bukkitPlayer.playSound(location, Sound.BLOCK_SNOW_BREAK, 0.8f, 1.0f);
    }

    private void giveRewards(NewYearPlayer player, Player bukkitPlayer, int layers) {
        BigNumber baseMoney = settings.getMoneyPerLayer().multiply(layers);
        BigNumber money = stats.applyBonus(player, baseMoney, NewYearStat.INCOME_BONUS);
        if (money.greaterThan(BigNumber.ZERO)) {
            GameResource reward = gameObjects.create(NewYearResource.MONEY);
            reward.setValue(money);
            player.addResource(NewYearResource.MONEY, money);
            showPickup(bukkitPlayer, "snow:money", reward);
        }
        BigNumber flakes = snowflakes.giveForSnow(player, settings.getSnowflakesPerLayer().multiply(layers));
        if (flakes.greaterThan(BigNumber.ZERO)) {
            GameResource reward = gameObjects.create(NewYearResource.SNOWFLAKES);
            reward.setValue(flakes);
            showPickup(bukkitPlayer, "snow:snowflakes", reward);
        }
    }

    private void showPickup(Player player, String key, GameResource reward) {
        messages.send(player, ResourcePickupPayload.CHANNEL, new ResourcePickupPayload(key, reward, 1, null, 0L));
    }

    /**
     * A rare artifact from the snow. The guide step about it gives one for sure.
     */
    private void dropArtifact(NewYearPlayer player) {
        if (!isArtifactGuideStep(player)) {
            artifacts.tryDropFromSnow(player);
        } else if (artifacts.drop(player, 1.0)) {
            player.incrementStatistic(GuideActionRequirement.SNOW_ARTIFACTS, new BigNumber(1));
        }
    }

    private boolean isArtifactGuideStep(NewYearPlayer player) {
        var state = player.getGuideState();
        return !state.isSkipped() && !state.isCompleted() && guide.getCurrentRequirement(player)
                .filter(current -> current.getRequirement() instanceof GuideActionRequirement action
                        && GuideActionRequirement.SNOW_ARTIFACTS.equals(action.getStatistic()))
                .isPresent();
    }

    @SuppressWarnings("deprecation")
    private CustomBlockData removeSnow(CustomWorldData worldData, World world, CustomBlockData snow) {
        if (worldData.getBlock(snow.getKey()).orElse(null) != snow) {
            return null;
        }
        worldData.removeBlock(snow);
        Block real = world.getBlockAt(snow.getX(), snow.getY(), snow.getZ());
        return new CustomBlockData(real.getX(), real.getY(), real.getZ(), real.getTypeId(), real.getData());
    }

    public void destroy(NewYearPlayer player) {
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            fakeMining.updateControlledTarget(bukkitPlayer, null);
            updateFocus(bukkitPlayer, null);
        } else {
            sentFocus.remove(player.getId());
        }
        Map<UUID, SnowField> playerFields = fields.remove(player.getId());
        if (playerFields == null) {
            return;
        }
        playerFields.forEach((worldId, field) -> player.getWorldData(worldId).ifPresent(worldData -> {
            List<CustomBlockData> changes = new ArrayList<>();
            for (SnowPile pile : field.piles.values()) {
                if (bukkitPlayer != null && bukkitPlayer.getWorld().getUID().equals(worldId)) {
                    CustomBlockData restored = removeSnow(worldData, bukkitPlayer.getWorld(), pile.block);
                    if (restored != null) {
                        changes.add(restored);
                    }
                } else if (worldData.getBlock(pile.block.getKey()).orElse(null) == pile.block) {
                    worldData.removeBlock(pile.block);
                }
            }
            if (!changes.isEmpty()) {
                PlayerUtils.sendBlockChanges(bukkitPlayer, bukkitPlayer.getWorld(), changes);
            }
        }));
    }

    public void clear() {
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player != null) {
                destroy(player);
            }
        }
        fields.clear();
        sentFocus.clear();
        areas.clear();
    }

    private record SnowArea(WorldZone zone, List<Block> points) {
    }

    private static final class SnowField {
        private final Map<Long, SnowPile> piles = new HashMap<>();
        private long nextSpawnAt;
    }

    private static final class SnowBlockData extends CustomBlockData {
        private SnowBlockData(Block block, int layers) {
            super(block.getX(), block.getY(), block.getZ(), Material.SNOW.getId(), (byte) (layers - 1));
        }

        private SnowBlockData(CustomBlockData block) {
            super(block);
        }

        @Override
        public boolean usesControlledMiningInput() {
            return true;
        }
    }

    private static final class SnowPile {
        private CustomBlockData block;
        private final int originalLayers;
        private final int maxHealth;
        private int health;

        private SnowPile(CustomBlockData block, int layers, int healthPerLayer) {
            this.block = block;
            this.originalLayers = layers;
            this.maxHealth = layers * healthPerLayer;
            this.health = maxHealth;
        }
    }
}
