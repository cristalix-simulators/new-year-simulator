package dev.jhonnik.newyear.snow;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.snow.config.SnowMiningConfig;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.ToolService;
import dev.jhonnik.newyear.tool.config.ToolDefinition;
import dev.jhonnik.newyear.tool.zone.ZoneToolService;
import dev.jhonnik.newyear.tree.TreeAttackPayload;
import dev.jhonnik.newyear.tree.TreeAttackService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.resource.GameResource;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.PlayerUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.simulator.world.CustomWorldData;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.BlockPosition;
import net.minecraft.server.v1_12_R1.PacketPlayOutBlockBreakAnimation;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@SuppressWarnings("deprecation")
public final class SnowMiningService {

    private static final double RAY_STEP = 0.05;

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<SnowMiningConfig> config;
    private final ZoneToolService zoneTools;
    private final ToolService tools;
    private final NewYearStatService stats;
    private final TreeAttackService attackInput;
    private final GameObjectService gameObjects;
    private final MessageService messages;
    private final SnowflakeService snowflakes;
    private final Map<UUID, SnowFocusPayload> sentFocus = new HashMap<>();
    private final Map<UUID, SnowArea> areas = new HashMap<>();
    private final Map<UUID, Map<UUID, SnowField>> fields = new HashMap<>();
    private final Map<UUID, Long> nextHitAt = new HashMap<>();
    private SnowMiningConfig settings;

    public SnowMiningService(
            SimulatorWorldService worldService,
            ConfigSupplier<SnowMiningConfig> config,
            ZoneToolService zoneTools,
            ToolService tools,
            NewYearStatService stats,
            TreeAttackService attackInput,
            GameObjectService gameObjects,
            MessageService messages,
            SnowflakeService snowflakes
    ) {
        this.worldService = worldService;
        this.config = config;
        this.zoneTools = zoneTools;
        this.tools = tools;
        this.stats = stats;
        this.attackInput = attackInput;
        this.gameObjects = gameObjects;
        this.messages = messages;
        this.snowflakes = snowflakes;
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

    public void reload() {
        clear();
        loadAreas();
    }

    public void tick() {
        if (areas.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            SnowArea area = areas.get(bukkitPlayer.getWorld().getUID());
            if (area == null || !area.zone().contains(bukkitPlayer)) {
                updateFocus(bukkitPlayer, null, false);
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
        SnowField field = fields.computeIfAbsent(player.getId(), ignored -> new HashMap<>())
                .computeIfAbsent(worldId, ignored -> new SnowField());
        CustomWorldData worldData = player.getOrAddWorldData(worldId);

        if (now >= field.nextSpawnAt && field.piles.size() < settings.getMaxActivePiles()) {
            refill(bukkitPlayer, worldData, area, field);
            field.nextSpawnAt = now + settings.getRespawnDelay().toMillis();
        }

        SnowPile pile = findTarget(bukkitPlayer, worldData, field);
        boolean mining = pile != null && attackInput.isAttacking(player.getId())
                && mine(player, bukkitPlayer, worldData, field, pile, now);
        updateFocus(bukkitPlayer, pile != null && pile.health > 0 ? pile : null, mining);
    }

    private void updateFocus(Player player, SnowPile pile, boolean mining) {
        UUID id = player.getUniqueId();
        if (pile == null) {
            if (sentFocus.remove(id) != null) {
                messages.send(player, SnowFocusPayload.CHANNEL, new SnowFocusPayload());
            }
            return;
        }

        SnowFocusPayload previous = sentFocus.get(id);
        if (previous != null && previous.getLayers() == pile.originalLayers
                && previous.getHealth() == pile.health && previous.getMaxHealth() == pile.maxHealth
                && previous.isMining() == mining) {
            return;
        }
        SnowFocusPayload focus = new SnowFocusPayload(pile.originalLayers, pile.health, pile.maxHealth, mining);
        sentFocus.put(id, focus);
        messages.send(player, SnowFocusPayload.CHANNEL, focus);
    }

    private boolean mine(
            NewYearPlayer player, Player bukkitPlayer, CustomWorldData worldData, SnowField field, SnowPile pile, long now
    ) {
        Tool shovel = zoneTools.getActiveTool(player, settings.getToolCategory()).orElse(null);
        if (shovel == null || !(shovel.getDisplay() instanceof ItemDisplay display)) {
            return false;
        }
        ItemStack shovelItem = display.getItem();
        if (shovelItem == null || !shovelItem.isSimilar(bukkitPlayer.getInventory().getItemInMainHand())) {
            return false;
        }
        if (now < nextHitAt.getOrDefault(player.getId(), 0L)) {
            return true;
        }
        Duration cooldown = tools.getDefinition(shovel.getName()).map(ToolDefinition::getUseCooldown).orElse(null);
        if (cooldown == null) {
            return false;
        }
        nextHitAt.put(player.getId(), now + cooldown.toMillis());
        hit(player, bukkitPlayer, worldData, field, pile, now);
        return true;
    }

    private void refill(
            Player player, CustomWorldData worldData, SnowArea area, SnowField field
    ) {
        Location location = player.getLocation();
        List<Block> available = new ArrayList<>();
        for (Block block : area.points()) {
            boolean occupied = block.getX() == location.getBlockX() && block.getZ() == location.getBlockZ()
                    && Math.abs(block.getY() - location.getBlockY()) <= 1;
            if (!occupied && isSpawnSurface(block) && worldData.getBlock(block.getBlockKey()).isEmpty()) {
                available.add(block);
            }
        }
        Collections.shuffle(available);
        List<CustomBlockData> changes = new ArrayList<>();
        int count = Math.min(available.size(), settings.getMaxActivePiles() - field.piles.size());
        for (int i = 0; i < count; i++) {
            Block point = available.get(i);
            int layers = ThreadLocalRandom.current().nextInt(settings.getMinLayers(), settings.getMaxLayers() + 1);
            CustomBlockData block = new CustomBlockData(
                    point.getX(), point.getY(), point.getZ(), Material.SNOW.getId(), (byte) (layers - 1)
            );
            SnowPile pile = new SnowPile(block, layers, settings.getHealthPerLayer(), field.nextAnimationId++);
            field.piles.put(block.getKey(), pile);
            worldData.addBlock(block);
            changes.add(block);
        }
        PlayerUtils.sendBlockChanges(player, player.getWorld(), changes);
    }

    private SnowPile findTarget(Player player, CustomWorldData worldData, SnowField field) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection();
        World world = player.getWorld();
        long previousKey = Long.MIN_VALUE;
        SnowPile pile = null;
        for (double distance = 0; distance <= settings.getReach(); distance += RAY_STEP) {
            double rayY = eye.getY() + direction.getY() * distance;
            int x = (int) Math.floor(eye.getX() + direction.getX() * distance);
            int y = (int) Math.floor(rayY);
            int z = (int) Math.floor(eye.getZ() + direction.getZ() * distance);
            if (y < 0 || y >= world.getMaxHeight()) {
                return null;
            }
            long key = WorldUtils.getBlockKey(x, y, z);
            if (key != previousKey) {
                previousKey = key;
                CustomBlockData override = worldData.getBlock(key).orElse(null);
                pile = field.piles.get(key);
                if (pile == null || pile.block != override) {
                    pile = null;
                    Material material = override == null
                            ? world.getBlockAt(x, y, z).getType()
                            : Material.getMaterial(override.getTypeId());
                    if (material == null || material.isSolid()) {
                        return null;
                    }
                }
            }
            if (pile != null && rayY - y <= (1 + pile.block.getData()) / 8.0) {
                return pile;
            }
        }
        return null;
    }

    private void hit(
            NewYearPlayer player, Player bukkitPlayer, CustomWorldData worldData, SnowField field,
            SnowPile pile, long now
    ) {
        CustomBlockData block = pile.block;
        Location location = new Location(bukkitPlayer.getWorld(), block.getX() + 0.5, block.getY(), block.getZ() + 0.5);
        pile.health = Math.max(0, pile.health - settings.getHitDamage());
        messages.send(bukkitPlayer, TreeAttackPayload.HIT_FEEDBACK_CHANNEL, "hit");

        if (pile.health == 0) {
            sendCracks(bukkitPlayer, pile, -1);
            field.piles.remove(block.getKey());
            if (field.piles.size() == settings.getMaxActivePiles() - 1) {
                field.nextSpawnAt = now + settings.getRespawnDelay().toMillis();
            }
            var restored = removeSnow(worldData, bukkitPlayer.getWorld(), block);
            if (restored != null) {
                PlayerUtils.sendBlockChanges(bukkitPlayer, bukkitPlayer.getWorld(), List.of(restored));
            }
            giveRewards(player, bukkitPlayer, pile.originalLayers);
            bukkitPlayer.playSound(location, Sound.BLOCK_SNOW_BREAK, 0.8f, 1.0f);
            return;
        }

        int stage = (int) (10L * (pile.maxHealth - pile.health) / pile.maxHealth);
        sendCracks(bukkitPlayer, pile, stage);
        bukkitPlayer.playSound(location, Sound.BLOCK_SNOW_HIT, 0.6f, 1.0f);
    }

    private void giveRewards(NewYearPlayer player, Player bukkitPlayer, int layers) {
        BigNumber baseMoney = settings.getMoneyPerLayer().multiply(layers);
        BigNumber money = stats.applyBonus(player, baseMoney, NewYearStat.INCOME_BONUS);
        if (money.greaterThan(BigNumber.ZERO)) {
            GameResource reward = gameObjects.create("money");
            reward.setValue(money);
            player.addResource("money", money);
            messages.send(bukkitPlayer, ResourcePickupPayload.CHANNEL,
                    new ResourcePickupPayload("snow:money", reward, 1, null, 0L));
        }
        snowflakes.giveForSnow(player, settings.getSnowflakesPerLayer().multiply(layers));
    }

    private void sendCracks(Player player, SnowPile pile, int stage) {
        CustomBlockData block = pile.block;
        BlockPosition position = new BlockPosition(block.getX(), block.getY(), block.getZ());
        PlayerUtils.send(player, new PacketPlayOutBlockBreakAnimation(pile.animationId, position, stage));
    }

    private CustomBlockData removeSnow(CustomWorldData worldData, World world, CustomBlockData snow) {
        if (worldData.getBlock(snow.getKey()).orElse(null) != snow) {
            return null;
        }
        worldData.removeBlock(snow);
        Block real = world.getBlockAt(snow.getX(), snow.getY(), snow.getZ());
        return new CustomBlockData(real.getX(), real.getY(), real.getZ(), real.getTypeId(), real.getData());
    }

    public void destroy(NewYearPlayer player) {
        nextHitAt.remove(player.getId());
        Player bukkitPlayer = player.getPlayer();
        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            updateFocus(bukkitPlayer, null, false);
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
                    if (pile.health < pile.maxHealth) {
                        sendCracks(bukkitPlayer, pile, -1);
                    }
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
        nextHitAt.clear();
        areas.clear();
    }

    private record SnowArea(WorldZone zone, List<Block> points) {
    }

    private static final class SnowField {
        private final Map<Long, SnowPile> piles = new HashMap<>();
        private long nextSpawnAt;
        private int nextAnimationId = Integer.MIN_VALUE;
    }

    private static final class SnowPile {
        private final CustomBlockData block;
        private final int originalLayers;
        private final int maxHealth;
        private final int animationId;
        private int health;

        private SnowPile(CustomBlockData block, int layers, int healthPerLayer, int animationId) {
            this.block = block;
            this.originalLayers = layers;
            this.maxHealth = layers * healthPerLayer;
            this.animationId = animationId;
            this.health = maxHealth;
        }
    }
}
