package dev.jhonnik.newyear.gift.delivery.order;

import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.gift.sleigh.CraftDeliveryState;
import dev.jhonnik.newyear.gift.sleigh.SleighOrderKind;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.World;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public final class GiftOrderCatalog {

    private final SimulatorWorldService worlds;
    private final GameObjectService objects;
    private final ConfigSupplier<ToyConfig> toys;
    private final ConfigSupplier<ToyMachineConfig> machines;
    private final ConfigSupplier<GiftConfig> gifts;
    private final ConfigSupplier<GiftCraftConfig> crafting;
    private final ConfigSupplier<WrappingPaperCraftConfig> paperCrafting;

    public GiftOrderCatalog(SimulatorWorldService worlds, GameObjectService objects,
                            ConfigSupplier<ToyConfig> toys, ConfigSupplier<ToyMachineConfig> machines,
                            ConfigSupplier<GiftConfig> gifts, ConfigSupplier<GiftCraftConfig> crafting,
                            ConfigSupplier<WrappingPaperCraftConfig> paperCrafting) {
        this.worlds = worlds;
        this.objects = objects;
        this.toys = toys;
        this.machines = machines;
        this.gifts = gifts;
        this.crafting = crafting;
        this.paperCrafting = paperCrafting;
    }

    /**
     * A new order the player can fulfil in the current world: a gift type and rarity that are made here, for a named
     * order a toy of this world as well, and the star conditions. Null when nothing can be made here.
     */
    public CraftDeliveryState.Order choose(NewYearPlayer player, SleighConfig settings) {
        String worldId = player.getCurrentWorld().getId();
        World world = player.getCurrentWorld().getMap().getWorld();
        List<ToyDefinition> availableToys = toys.get().getToys().stream()
                .filter(toy -> worldId.equals(toy.getWorldId())).toList();

        Set<Integer> levels = machines.get().getToyMachines().stream()
                .filter(machine -> world.equals(worlds.requireLocation(machine.getPoint()).getWorld()))
                .filter(machine -> machine.getDonateProductId() == null || machine.getDonateProductId().isBlank()
                        || player.hasPerk(machine.getDonateProductId()))
                .map(machine -> machine.getLevel()).collect(Collectors.toSet());
        levels.retainAll(crafting.get().getStations().stream()
                .filter(station -> world.equals(worlds.requireLocation(station.getPoint()).getWorld()))
                .map(station -> station.getLevel()).collect(Collectors.toSet()));
        levels.retainAll(paperCrafting.get().getStations().stream()
                .filter(station -> world.equals(worlds.requireLocation(station.getPoint()).getWorld()))
                .map(station -> station.getLevel()).collect(Collectors.toSet()));

        Set<String> paperRecipes = paperCrafting.get().getRecipes().stream()
                .map(recipe -> recipe.getResultName()).collect(Collectors.toSet());
        Set<Rarity> paperRarities = objects.getAllDefinitions(WrappingPaperDefinition.class).stream()
                .filter(paper -> paperRecipes.contains(paper.getName()))
                .map(WrappingPaperDefinition::getRarity).collect(Collectors.toSet());
        Map<Rarity, Double> rarityWeights = availableToys.stream().collect(Collectors.groupingBy(
                ToyDefinition::getRarity,
                Collectors.summingDouble(toy -> toy.getChance())));
        Map<Rarity, List<GiftDefinition>> available = gifts.get().getGifts().stream()
                .filter(gift -> paperRarities.contains(gift.getRarity()))
                .filter(gift -> rarityWeights.getOrDefault(gift.getRarity(), 0.0) > 0)
                .filter(gift -> gift.getLevels().stream().anyMatch(level -> levels.contains(level.getLevel())))
                .collect(Collectors.groupingBy(GiftDefinition::getRarity));
        if (availableToys.isEmpty() || available.isEmpty()) {
            return null;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();
        double totalWeight = available.keySet().stream()
                .mapToDouble(rarity -> rarityWeights.get(rarity)).sum();
        double roll = random.nextDouble(totalWeight);
        Rarity rarity = null;
        for (Rarity candidate : Rarity.values()) {
            if (!available.containsKey(candidate)) {
                continue;
            }
            rarity = candidate;
            roll -= rarityWeights.get(candidate);
            if (roll < 0) {
                break;
            }
        }
        List<GiftDefinition> definitions = available.get(rarity);
        GiftDefinition definition = definitions.get(random.nextInt(definitions.size()));

        CraftDeliveryState.Order order = new CraftDeliveryState.Order();
        order.setGiftName(definition.getName());
        order.setDisplayName(definition.getDisplayName());
        order.setRarity(rarity);
        if (random.nextDouble() < settings.getNamedOrderChance()) {
            ToyDefinition toy = randomToy(availableToys);
            order.setKind(SleighOrderKind.NAMED);
            order.setToyName(toy.getName());
            order.setToyDisplayName(toy.getDisplayName());
            order.setToyRarity(toy.getRarity());
        }
        addStars(order, availableToys, settings);
        return order;
    }

    /** The model of a gift type, null when the gift is no longer configured. */
    public ModelDisplay giftModel(String giftName) {
        return gifts.get().getGifts().stream()
                .filter(gift -> gift.getName().equals(giftName))
                .findFirst().map(GiftDefinition::getModelDisplay).orElse(null);
    }

    /** The model of a toy, null when the toy is no longer configured. */
    public ModelDisplay toyModel(String toyName) {
        return toys.get().getToys().stream()
                .filter(toy -> toy.getName().equals(toyName))
                .findFirst().map(ToyDefinition::getModelDisplay).orElse(null);
    }

    /**
     * A toy of the world, as likely as a regular toy machine drops it, so that rare toys are rarely asked for.
     */
    private ToyDefinition randomToy(List<ToyDefinition> pool) {
        Map<Rarity, Double> chances = machines.get().getRegularRarityChances();
        Map<Rarity, Double> rarityWeights = new EnumMap<>(Rarity.class);
        for (ToyDefinition toy : pool) {
            rarityWeights.merge(toy.getRarity(), toy.getChance(), Double::sum);
        }
        Map<ToyDefinition, Double> weights = new LinkedHashMap<>();
        for (ToyDefinition toy : pool) {
            double rarityWeight = rarityWeights.get(toy.getRarity());
            weights.put(toy, toy.getChance() / rarityWeight * chances.getOrDefault(toy.getRarity(), rarityWeight));
        }
        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        double roll = ThreadLocalRandom.current().nextDouble(total);
        for (Map.Entry<ToyDefinition, Double> entry : weights.entrySet()) {
            roll -= entry.getValue();
            if (roll < 0) {
                return entry.getKey();
            }
        }
        return pool.getLast();
    }

    /**
     * Rolls each star condition the order can have by its chance. Every order gets at least one, so there is always
     * something to make a better gift for.
     */
    private void addStars(CraftDeliveryState.Order order, List<ToyDefinition> availableToys, SleighConfig settings) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // The lowest rarity is met by any toy, so a star asks for one of the higher ones.
        List<Rarity> toyRarities = order.getKind() == SleighOrderKind.REGULAR
                ? availableToys.stream().map(ToyDefinition::getRarity).distinct().sorted().skip(1).toList()
                : List.of();
        double maximumWeight = Math.min(settings.getMaximumStarWeight(), toys.get().getMaxWeight());

        Map<Star, Double> stars = new EnumMap<>(Star.class);
        if (!toyRarities.isEmpty()) {
            stars.put(Star.TOY_RARITY, settings.getToyRarityStarChance());
        }
        stars.put(Star.CONDITION, settings.getConditionStarChance());
        if (settings.getMinimumStarWeight() <= maximumWeight) {
            stars.put(Star.WEIGHT, settings.getWeightStarChance());
        }

        List<Star> chosen = stars.entrySet().stream()
                .filter(entry -> random.nextDouble() < entry.getValue())
                .map(Map.Entry::getKey).collect(Collectors.toCollection(ArrayList::new));
        if (chosen.isEmpty()) {
            List<Star> options = List.copyOf(stars.keySet());
            chosen.add(options.get(random.nextInt(options.size())));
        }

        for (Star star : chosen) {
            switch (star) {
                case TOY_RARITY -> order.setMinToyRarity(toyRarities.get(random.nextInt(toyRarities.size())));
                case CONDITION -> order.setMinCondition(
                        settings.getStarConditions().get(random.nextInt(settings.getStarConditions().size())));
                // Rounded down to a tenth, so it never asks for more than a toy can weigh.
                case WEIGHT -> order.setMinWeight(Math.max(settings.getMinimumStarWeight(), Math.floor(
                        random.nextDouble(settings.getMinimumStarWeight(), Math.nextUp(maximumWeight)) * 10) / 10.0));
            }
        }
    }

    private enum Star {
        TOY_RARITY, CONDITION, WEIGHT
    }
}
