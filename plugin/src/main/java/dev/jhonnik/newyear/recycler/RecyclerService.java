package dev.jhonnik.newyear.recycler;

import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.level.LevelledGameObject;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.recycler.config.RecyclerConfig;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.tree.wood.config.WoodDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.visual.VisualObjectService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class RecyclerService {

    public enum Station {
        FLOWERS,
        WOOD
    }

    private static final int MAX_COMPLETIONS_PER_TICK = 500;

    private final ConfigSupplier<RecyclerConfig> config;
    private final GameObjectService objects;
    private final NewYearPlayerService players;
    private final VisualObjectService visuals;

    private final Map<Station, List<RecyclerBar>> bars = new EnumMap<>(Station.class);


    public RecyclerService(ConfigSupplier<RecyclerConfig> config, GameObjectService objects, NewYearPlayerService players, VisualObjectService visuals) {
        this.config = config;
        this.objects = objects;
        this.players = players;
        this.visuals = visuals;
    }

    public void deposit(
            NewYearPlayer player,
            Station station
    ) {
        List<? extends NewYearResourceObject> items =
                station == Station.FLOWERS
                        ? new ArrayList<>(
                        player.getInventory().getItems(Flower.class)
                )
                        : new ArrayList<>(
                        player.getInventory().getItems(Wood.class)
                );

        boolean acceptedAnything = false;

        for (NewYearResourceObject item : items) {
            if (!accept(player, item)) {
                continue;
            }

            players.takeItem(player, (GameObject) item);
            acceptedAnything = true;
        }

        RecyclerState state = state(player, station);

        if (!acceptedAnything) {
            flushReadyOutputs(player, state);
        }

        refresh(player, station);
    }

    private RecyclerStock recipeFor(NewYearResourceObject item, Station station) {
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

        int level = ((LevelledGameObject) item).getLevel();

        RecyclerStock stock = new RecyclerStock();
        stock.setInputName(item.getName());
        stock.setInputLevel(level);
        stock.setOutputName(outputName);
        stock.setOutputLevel(level);
        stock.setUnitDurationMillis(duration);

        return stock;
    }

    public void tick() {
        long now = System.currentTimeMillis();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();
            if (player == null) {
                continue;
            }

            tick(player, Station.FLOWERS, now);
            tick(player, Station.WOOD, now);
        }
    }

    private void tick(NewYearPlayer player, Station station, long now) {
        RecyclerState state = state(player, station);
        boolean changed = false;

        if (state.getActiveStock() == null && hasInput(state)) {
            selectNext(state, now);
            changed = true;
        }

        int completed = 0;
        while (state.getActiveStock() != null && state.getActiveFinishesAt() <= now && completed < MAX_COMPLETIONS_PER_TICK) {
            RecyclerStock active = state.getActiveStock();
            long completedAt = state.getActiveFinishesAt();

            state.getReadyOutputs()
                    .computeIfAbsent(active.getOutputName() + ":" + active.getOutputLevel(), ignored -> new BigNumber())
                    .add(1);

            active.getRemainingCount().subtract(1);

            if (!active.getRemainingCount().greaterThan(BigNumber.ZERO)) {
                int removedIndex = state.getActiveIndex();
                state.getStocks().remove(removedIndex);
            }

            state.setActiveIndex(-1);
            state.setActiveStartedAt(0);
            state.setActiveFinishesAt(0);

            if (hasInput(state)) {
                selectNext(state, completedAt);
            }

            completed++;
            changed = true;
        }

        if (changed) {
            flushReadyOutputs(player, state);
            refresh(player, station);
        }
    }

    private boolean hasInput(RecyclerState state) {
        return state.getStocks().stream()
                .anyMatch(stock -> stock.getRemainingCount() != null && stock.getRemainingCount().greaterThan(BigNumber.ZERO));
    }

    private void selectNext(RecyclerState state, long startsAt) {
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
        state.setActiveFinishesAt(saturatedAdd(startsAt, active.getUnitDurationMillis()));
    }

    private boolean flushReadyOutputs(NewYearPlayer player, RecyclerState state) {
        boolean changed = false;
        SimulatorPlayerInventory inventory = player.getInventory();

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

            String outputName = separator < 0
                    ? key
                    : key.substring(0, separator);

            int outputLevel = separator < 0
                    ? 1
                    : Integer.parseInt(key.substring(separator + 1));

            NewYearResourceObject existing = inventory
                    .<NewYearResourceObject>getItems(NewYearResourceObject.SECTION)
                    .stream()
                    .filter(item -> item.getStackKey().equals(outputName + ":" + outputLevel))
                    .findFirst()
                    .orElse(null);

            if (existing != null) {
                existing.getQuantity().add(quantity);
                iterator.remove();
                changed = true;
                continue;
            }

            GameObject created = objects.create(outputName);

            if (!(created instanceof NewYearResourceObject output)
                    || !(output instanceof LevelledGameObject levelled)) {
                throw new IllegalStateException(
                        "Recycler output is not a levelled resource: " + outputName
                );
            }

            levelled.setLevel(outputLevel);
            output.setQuantity(quantity.copy());

            if (players.addItem(player, output)) {
                iterator.remove();
                changed = true;
            }
        }

        return changed;
    }

    public boolean accept(NewYearPlayer player, NewYearResourceObject resource) {
        return acceptAll(player, List.of(resource), System.currentTimeMillis());
    }

    public boolean acceptAll(NewYearPlayer player, List<? extends NewYearResourceObject> resources, long acceptedAt) {
        if (resources == null || resources.isEmpty()) {
            return true;
        }

        long startsAt = Math.max(1, acceptedAt);

        record Accepted(
                Station station,
                RecyclerStock stock,
                BigNumber quantity
        ) {
        }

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

            accepted.add(new Accepted(station, recipe, resource.getQuantity().copy()));
        }

        for (Accepted entry : accepted) {
            enqueue(
                    player,
                    entry.station(),
                    entry.stock(),
                    entry.quantity(),
                    startsAt
            );
        }

        accepted.stream()
                .map(Accepted::station)
                .distinct()
                .forEach(station -> refresh(player, station));

        return true;
    }

    private void enqueue(
            NewYearPlayer player,
            Station station,
            RecyclerStock recipe,
            BigNumber quantity,
            long startsAt
    ) {
        RecyclerState state = state(player, station);

        RecyclerStock existing = state.getStocks().stream()
                .filter(stock -> stock.getInputName().equals(recipe.getInputName()))
                .filter(stock -> stock.getInputLevel() == recipe.getInputLevel())
                .findFirst()
                .orElse(null);

        if (existing == null) {
            recipe.setRemainingCount(quantity.copy());
            state.getStocks().add(recipe);
        } else {
            existing.getRemainingCount().add(quantity);
        }

        if (state.getActiveStock() == null) {
            selectNext(state, startsAt);
        }
    }

    public void registerBar(Station station, RecyclerBar bar) {
        bars.computeIfAbsent(station, ignored -> new ArrayList<>())
                .add(bar);
    }

    public void refresh(NewYearPlayer player, Station station) {
        List<RecyclerBar> stationBars = bars.get(station);

        if (stationBars != null && !stationBars.isEmpty()) {
            visuals.updateViewers(player, stationBars);
        }
    }

    public RecyclerState state(NewYearPlayer player, Station station) {
        return station == Station.FLOWERS ? player.getFlowerRecycler() : player.getWoodRecycler();
    }

    public long remainingMillis(RecyclerState state, long now) {
        double result = 0;

        for (RecyclerStock stock : state.getStocks()) {
            double count = stock.getRemainingCount().toDouble();

            if (stock == state.getActiveStock()) {
                count = Math.max(0, count - 1);
            }

            result += count * stock.getUnitDurationMillis();
        }

        if (state.getActiveStock() != null) {
            result += Math.max(0, state.getActiveFinishesAt() - now);
        }

        if (!Double.isFinite(result) || result >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }

        return Math.max(0, (long) result);
    }

    private long saturatedAdd(long a, long b) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }

    public void resetForRebirth(NewYearPlayer player) {
        player.setFlowerRecycler(new RecyclerState());
        player.setWoodRecycler(new RecyclerState());

        refresh(player, Station.FLOWERS);
        refresh(player, Station.WOOD);
    }
}