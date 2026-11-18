package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.recycler.config.RecyclerConfig;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.tree.wood.config.WoodDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class RecyclerService {

    public enum Station {
        FLOWERS,
        WOOD
    }

    public static final String SPEED_DONATE_ID = "recycler-speed-x2";
    public static final String OFFLINE_DONATE_ID = "offline-processing";

    private static final int MAX_COMPLETIONS_PER_TICK = 500;
    private static final long MILLIS_PER_TICK = 50;

    private final Plugin plugin;
    private final ConfigSupplier<RecyclerConfig> config;
    private final GameObjectService objects;
    private final NewYearPlayerService players;
    private final VisualObjectService visuals;
    private final NewYearStatService newYearStatService;

    private final Map<Station, List<RecyclerBar>> bars = new EnumMap<>(Station.class);
    private final Map<UUID, ScheduledCompletion> scheduledCompletions = new HashMap<>();

    public RecyclerService(
            Plugin plugin,
            ConfigSupplier<RecyclerConfig> config,
            GameObjectService objects,
            NewYearPlayerService players,
            VisualObjectService visuals,
            NewYearStatService newYearStatService
    ) {
        this.plugin = plugin;
        this.config = config;
        this.objects = objects;
        this.players = players;
        this.visuals = visuals;
        this.newYearStatService = newYearStatService;
    }

    private Map<Integer, RecyclerState> states(NewYearPlayer player, Station station) {
        return station == Station.FLOWERS ? player.getFlowerRecyclers() : player.getWoodRecyclers();
    }

    public RecyclerState findState(NewYearPlayer player, Station station, int level) {
        return states(player, station).get(level);
    }

    public Display getItemDisplay(NewYearResourceObject resource) {
        if (resource instanceof Flower || resource instanceof Wood) {
            String baseUrl = config.get().getInputTextureBaseUrl();
            TextureDisplay display = new TextureDisplay();
            display.setPath((baseUrl.endsWith("/") ? baseUrl : baseUrl + "/") + resource.getName() + ".png");
            return display;
        }
        return resource.getDisplay().copy();
    }

    private RecyclerState requireState(NewYearPlayer player, Station station, int level, long startsAt) {
        if (level < 1) {
            throw new IllegalArgumentException("Invalid recycler resource level: " + level);
        }
        return states(player, station).computeIfAbsent(level, ignored -> {
            RecyclerState state = new RecyclerState();
            state.setLastProcessedAt(startsAt);
            return state;
        });
    }

    public void deposit(NewYearPlayer player, Station station, int level) {
        if (level < 1) {
            throw new IllegalArgumentException("Invalid recycler resource level: " + level);
        }

        List<? extends NewYearResourceObject> items = station == Station.FLOWERS
                ? new ArrayList<>(player.getInventory().getItems(Flower.class))
                : new ArrayList<>(player.getInventory().getItems(Wood.class));

        for (NewYearResourceObject item : items) {
            if (!(item instanceof LevelledGameObject levelled) || levelled.getLevel() != level) {
                continue;
            }
            if (accept(player, item)) {
                players.takeItem(player, (GameObject) item);
            }
        }

        RecyclerState state = findState(player, station, level);
        if (state != null) {
            flushReadyOutputs(player, state);
        }
        refresh(player, station);
    }

    private RecyclerStock recipeFor(NewYearResourceObject item, Station station) {
        if (!(item instanceof LevelledGameObject levelled) || levelled.getLevel() < 1) {
            return null;
        }

        String outputName;
        long duration;

        if (station == Station.FLOWERS && item instanceof Flower flower) {
            FlowerDefinition definition = objects.requireDefinition(flower.getName());
            outputName = config.get().getPaintByRarity().get(definition.getRarity());
            if (outputName == null) {
                return null;
            }

            GameObject output = objects.create(outputName);
            if (!(output instanceof Paint paint) || paint.getRarity() != definition.getRarity()) {
                throw new IllegalStateException("Invalid paint mapping for flower " + flower.getName());
            }

            duration = definition.getRecycleDuration().toMillis();
        } else if (station == Station.WOOD && item instanceof Wood wood) {
            WoodDefinition definition = objects.requireDefinition(wood.getName());
            outputName = config.get().getPaperName();

            if (!(objects.create(outputName) instanceof Paper)) {
                throw new IllegalStateException("Configured paperName is not Paper: " + outputName);
            }

            duration = definition.getRecycleDuration().toMillis();
        } else {
            return null;
        }

        if (duration <= 0) {
            throw new IllegalStateException("Invalid recycle duration for " + item.getName());
        }

        RecyclerStock stock = new RecyclerStock();
        stock.setInputName(item.getName());
        stock.setInputLevel(levelled.getLevel());
        stock.setOutputName(outputName);
        stock.setOutputLevel(levelled.getLevel());
        stock.setUnitDurationMillis(duration);
        return stock;
    }

    public boolean accept(NewYearPlayer player, NewYearResourceObject resource) {
        return acceptAll(player, List.of(resource), System.currentTimeMillis());
    }

    public boolean acceptAll(NewYearPlayer player, List<? extends NewYearResourceObject> resources, long acceptedAt) {
        return acceptAll(player, resources, acceptedAt, null);
    }

    public boolean acceptAll(NewYearPlayer player, List<? extends NewYearResourceObject> resources, long acceptedAt, RecyclerSimulationContext context) {
        if (resources == null || resources.isEmpty()) {
            return true;
        }

        record Accepted(Station station, RecyclerStock stock, BigNumber quantity) {}

        List<Accepted> accepted = new ArrayList<>();

        for (NewYearResourceObject resource : resources) {
            if (resource == null || resource.getQuantity() == null || !resource.getQuantity().greaterThan(BigNumber.ZERO)) {
                return false;
            }

            Station station;
            if (resource instanceof Flower) {
                station = Station.FLOWERS;
            } else if (resource instanceof Wood) {
                station = Station.WOOD;
            } else {
                return false;
            }

            RecyclerStock recipe = recipeFor(resource, station);
            if (recipe == null) {
                return false;
            }

            accepted.add(new Accepted(station, recipe, resource.getQuantity()));
        }

        long startsAt = Math.max(1L, acceptedAt);
        if (context != null && !context.isProcessingEnabled()) {
            startsAt = Math.max(startsAt, context.getResumeAt());
        }

        for (Accepted entry : accepted) {
            RecyclerState state = requireState(player, entry.station(), entry.stock().getInputLevel(), startsAt);

            if (context == null || context.isProcessingEnabled()) {
                advance(player, state, startsAt, context, Integer.MAX_VALUE);
            }

            enqueue(player, state, entry.stock(), entry.quantity(), startsAt, context);
        }

        if (context == null) {
            accepted.stream().map(Accepted::station).distinct().forEach(station -> refresh(player, station));
            scheduleNextCompletion(player);
        }

        return true;
    }

    private void enqueue(NewYearPlayer player, RecyclerState state, RecyclerStock recipe, BigNumber quantity, long startsAt, RecyclerSimulationContext context) {
        startsAt = Math.max(startsAt, state.getLastProcessedAt());

        RecyclerStock existing = state.getStocks().stream()
                .filter(stock -> stock.getInputName().equals(recipe.getInputName()))
                .filter(stock -> stock.getInputLevel() == recipe.getInputLevel())
                .findFirst()
                .orElse(null);

        if (existing == null) {
            recipe.setRemainingCount(quantity);
            state.getStocks().add(recipe);
        } else {
            existing.setRemainingCount(existing.getRemainingCount().add(quantity));
        }

        if (state.getActiveStock() == null) {
            selectNext(player, state, startsAt, context);
        }
    }

    public void tick() {
        long now = System.currentTimeMillis();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null || !player.isModsLoaded()) {
                continue;
            }
            process(player, now, null, MAX_COMPLETIONS_PER_TICK);
            scheduleNextCompletion(player);
        }
    }

    public void processUntil(NewYearPlayer player, long now) {
        cancelCompletion(player.getId());
        process(player, now, null, Integer.MAX_VALUE);
    }

    private void scheduleNextCompletion(NewYearPlayer player) {
        UUID playerId = player.getId();
        long deadline = Long.MAX_VALUE;
        for (Station station : Station.values()) {
            for (RecyclerState state : states(player, station).values()) {
                if (state.getActiveStock() != null) {
                    deadline = Math.min(deadline, state.getActiveFinishesAt());
                }
            }
        }

        ScheduledCompletion scheduled = scheduledCompletions.get(playerId);
        if (scheduled != null && scheduled.deadline() == deadline) {
            return;
        }
        cancelCompletion(playerId);
        if (deadline == Long.MAX_VALUE || !player.isModsLoaded()) {
            return;
        }

        long remaining = Math.max(0, deadline - System.currentTimeMillis());
        long delay = Math.max(1, Math.ceilDiv(remaining, MILLIS_PER_TICK));
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> completeDueWork(playerId), delay);
        scheduledCompletions.put(playerId, new ScheduledCompletion(deadline, task));
    }

    private void completeDueWork(UUID playerId) {
        scheduledCompletions.remove(playerId);
        Player bukkitPlayer = Bukkit.getPlayer(playerId);
        NewYearPlayer player = bukkitPlayer == null ? null : bukkitPlayer.getBungeePlayer();
        if (player == null || !bukkitPlayer.isOnline() || !player.isModsLoaded()) {
            return;
        }

        process(player, System.currentTimeMillis(), null, MAX_COMPLETIONS_PER_TICK);
        scheduleNextCompletion(player);
    }

    private void cancelCompletion(UUID playerId) {
        ScheduledCompletion scheduled = scheduledCompletions.remove(playerId);
        if (scheduled != null) {
            scheduled.task().cancel();
        }
    }

    public void shutdown() {
        scheduledCompletions.values().forEach(completion -> completion.task().cancel());
        scheduledCompletions.clear();
    }

    private void process(NewYearPlayer player, long now, RecyclerSimulationContext context, int completionLimit) {
        for (Station station : Station.values()) {
            boolean changed = false;

            for (RecyclerState state : states(player, station).values()) {
                changed |= advance(player, state, now, context, completionLimit);
            }

            if (changed && context == null) {
                refresh(player, station);
            }
        }
    }

    private boolean advance(NewYearPlayer player, RecyclerState state, long now, RecyclerSimulationContext context, int completionLimit) {
        if (context != null && !context.isProcessingEnabled()) {
            return false;
        }

        now = Math.max(now, state.getLastProcessedAt());
        boolean changed = false;

        if (state.getActiveStock() == null && hasInput(state)) {
            long startsAt = state.getLastProcessedAt() > 0 ? state.getLastProcessedAt() : now;
            selectNext(player, state, startsAt, context);
            changed = true;
        }

        int completed = 0;

        while (state.getActiveStock() != null && state.getActiveFinishesAt() <= now && completed < completionLimit) {
            RecyclerStock active = state.getActiveStock();
            long completedAt = state.getActiveFinishesAt();

            String outputKey = active.getOutputName() + ":" + active.getOutputLevel();

            state.getReadyOutputs().merge(outputKey, new BigNumber(1), BigNumber::add);

            if (context != null) {
                context.recordOutput(active.getOutputName(), active.getOutputLevel());
            }

            active.setRemainingCount(active.getRemainingCount().subtract(1));

            if (!active.getRemainingCount().greaterThan(BigNumber.ZERO)) {
                state.getStocks().remove(state.getActiveIndex());
            }

            state.setActiveIndex(-1);
            state.setActiveStartedAt(0);
            state.setActiveFinishesAt(0);

            if (hasInput(state)) {
                selectNext(player, state, completedAt, context);
            }

            completed++;
            changed = true;
        }

        state.setLastProcessedAt(now);

        if (context == null) {
            changed |= flushReadyOutputs(player, state);
        }

        return changed;
    }

    public RecyclerSimulationContext beginOfflineSimulation(NewYearPlayer player, long now) {
        RecyclerSimulationContext context = new RecyclerSimulationContext(now, player.hasPerk(OFFLINE_DONATE_ID));

        for (Station station : Station.values()) {
            for (RecyclerState state : states(player, station).values()) {
                long previous = state.getLastProcessedAt();

                if (previous <= 0 || previous > now) {
                    previous = now;
                }

                if (state.getActiveStock() != null) {
                    long remaining = Math.max(0L, state.getActiveFinishesAt() - previous);

                    if (context.isProcessingEnabled()) {
                        state.setActiveStartedAt(previous);
                        state.setActiveFinishesAt(saturatedAdd(previous, saturatedAdd(remaining, remaining)));
                    } else {
                        long pause = now - previous;
                        state.setActiveStartedAt(saturatedAdd(state.getActiveStartedAt(), pause));
                        state.setActiveFinishesAt(saturatedAdd(state.getActiveFinishesAt(), pause));
                    }
                }

                state.setLastProcessedAt(context.isProcessingEnabled() ? previous : now);
            }
        }

        return context;
    }

    public void finishOfflineSimulation(NewYearPlayer player, RecyclerSimulationContext context) {
        long now = context.getResumeAt();

        if (context.isProcessingEnabled()) {
            process(player, now, context, Integer.MAX_VALUE);

            for (Station station : Station.values()) {
                for (RecyclerState state : states(player, station).values()) {
                    if (state.getActiveStock() == null) {
                        continue;
                    }

                    long remaining = Math.max(0L, state.getActiveFinishesAt() - now);
                    long onlineRemaining = remaining / 2 + remaining % 2;

                    state.setActiveStartedAt(now);
                    state.setActiveFinishesAt(saturatedAdd(now, onlineRemaining));
                }
            }

            player.setPendingRecyclerOfflineReport(createOfflineReport(context));
        }

        for (Station station : Station.values()) {
            for (RecyclerState state : states(player, station).values()) {
                state.setLastProcessedAt(now);
                flushReadyOutputs(player, state);
            }
        }
    }

    private String createOfflineReport(RecyclerSimulationContext context) {
        String report = NewYearI18n.RECYCLER_RECYCLER_SERVICE_OFFLINE_REPORT_HEADER;
        if (context.getProduction().isEmpty()) {
            return SimulatorI18n.of(NewYearI18n.COMMON_JOIN_TEXT, report,
                    NewYearI18n.RECYCLER_RECYCLER_SERVICE_OFFLINE_REPORT_EMPTY);
        }

        for (var entry : context.getProduction().entrySet()) {
            String key = entry.getKey();
            int separator = key.lastIndexOf(':');
            String name = key.substring(0, separator);
            int level = Integer.parseInt(key.substring(separator + 1));
            String line = SimulatorI18n.of(NewYearI18n.RECYCLER_OFFLINE_REPORT_LINE,
                    objects.create(name).getDisplayName(), level, entry.getValue().getFormatted());
            report = SimulatorI18n.of(NewYearI18n.COMMON_JOIN_TEXT, report, line);
        }

        return report;
    }

    private double getSpeedMultiplier(NewYearPlayer player) {
        return player.hasPerk(SPEED_DONATE_ID) ? 2.0 : 1.0;
    }

    private long getUnitDurationMillis(NewYearPlayer player, RecyclerStock stock, RecyclerSimulationContext context) {
        long duration = newYearStatService.getDurationMillis(player, stock.getUnitDurationMillis(), NewYearStat.PROCESSING_SPEED);

        if (player.hasPerk(SPEED_DONATE_ID)) {
            duration = duration / 2 + duration % 2;
        }

        duration = Math.max(1L, duration);

        return context == null ? duration : saturatedAdd(duration, duration);
    }

    private boolean hasInput(RecyclerState state) {
        return state.getStocks().stream().anyMatch(stock ->
                stock.getRemainingCount() != null && stock.getRemainingCount().greaterThan(BigNumber.ZERO)
        );
    }

    private void selectNext(NewYearPlayer player, RecyclerState state, long startsAt, RecyclerSimulationContext context) {
        List<RecyclerStock> stocks = state.getStocks();
        long maxExponent = Long.MIN_VALUE;

        for (RecyclerStock stock : stocks) {
            BigNumber count = stock.getRemainingCount();
            if (count != null && count.greaterThan(BigNumber.ZERO)) {
                maxExponent = Math.max(maxExponent, count.getExponent());
            }
        }

        if (maxExponent == Long.MIN_VALUE) {
            state.setActiveIndex(-1);
            return;
        }

        double totalWeight = 0;
        double[] weights = new double[stocks.size()];

        for (int i = 0; i < stocks.size(); i++) {
            BigNumber count = stocks.get(i).getRemainingCount();
            if (count == null || !count.greaterThan(BigNumber.ZERO)) {
                continue;
            }

            long difference = count.getExponent() - maxExponent;
            weights[i] = difference < -320 ? 0 : count.getMantissa() * Math.pow(10, difference);
            totalWeight += weights[i];
        }

        double target = ThreadLocalRandom.current().nextDouble(totalWeight);
        int selected = -1;

        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0) {
                continue;
            }

            selected = i;
            target -= weights[i];

            if (target < 0) {
                break;
            }
        }

        RecyclerStock active = stocks.get(selected);
        state.setActiveIndex(selected);
        state.setActiveStartedAt(startsAt);
        state.setActiveFinishesAt(saturatedAdd(startsAt, getUnitDurationMillis(player, active, context)));
    }

    private boolean flushReadyOutputs(NewYearPlayer player, RecyclerState state) {
        boolean changed = false;
        var iterator = state.getReadyOutputs().entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, BigNumber> entry = iterator.next();
            BigNumber quantity = entry.getValue();

            if (quantity == null || !quantity.greaterThan(BigNumber.ZERO)) {
                iterator.remove();
                changed = true;
                continue;
            }

            String key = entry.getKey();
            int separator = key.lastIndexOf(':');
            String outputName = key.substring(0, separator);
            int outputLevel = Integer.parseInt(key.substring(separator + 1));

            NewYearResourceObject existing = player.getInventory()
                    .getItems(NewYearResourceObject.class)
                    .stream()
                    .filter(item -> item.getStackKey().equals(key))
                    .findFirst()
                    .orElse(null);

            if (existing != null) {
                existing.setQuantity(existing.getQuantity().add(quantity));
                iterator.remove();
                changed = true;
                continue;
            }

            GameObject created = objects.create(outputName);

            if (!(created instanceof NewYearResourceObject output) || !(output instanceof LevelledGameObject levelled)) {
                throw new IllegalStateException("Recycler output is not a levelled resource: " + outputName);
            }

            levelled.setLevel(outputLevel);
            output.setQuantity(quantity);

            if (players.addItem(player, output)) {
                iterator.remove();
                changed = true;
            }
        }

        return changed;
    }

    public long remainingMillis(NewYearPlayer player, RecyclerState state, long now) {
        if (state == null) {
            return 0;
        }

        double result = 0;
        RecyclerStock active = state.getActiveStock();

        for (RecyclerStock stock : state.getStocks()) {
            double count = stock.getRemainingCount().toDouble();
            if (stock == active) {
                count = Math.max(0, count - 1);
            }
            result += count * getUnitDurationMillis(player, stock, null);
        }

        if (active != null) {
            result += Math.max(0, state.getActiveFinishesAt() - now);
        }

        if (!Double.isFinite(result) || result >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }

        return Math.max(0L, (long) Math.ceil(result));
    }

    public void registerBar(Station station, RecyclerBar bar) {
        bars.computeIfAbsent(station, ignored -> new ArrayList<>()).add(bar);
    }

    public void refresh(NewYearPlayer player, Station station) {
        List<RecyclerBar> stationBars = bars.get(station);
        if (stationBars != null && !stationBars.isEmpty()) {
            visuals.updateViewers(player, stationBars);
        }
    }

    public void resetForRebirth(NewYearPlayer player) {
        cancelCompletion(player.getId());
        player.getFlowerRecyclers().clear();
        player.getWoodRecyclers().clear();
        player.setPendingRecyclerOfflineReport(null);

        refresh(player, Station.FLOWERS);
        refresh(player, Station.WOOD);
    }

    private record ScheduledCompletion(
            long deadline,
            BukkitTask task
    ) {
    }

    private long saturatedAdd(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }
}
