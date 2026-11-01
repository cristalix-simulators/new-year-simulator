package dev.jhonnik.newyear.gift.delivery.order;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.config.GiftConfig;
import dev.jhonnik.newyear.gift.config.GiftDefinition;
import dev.jhonnik.newyear.gift.craft.config.GiftCraftConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.toy.config.ToyConfig;
import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.jhonnik.newyear.toy.machine.config.ToyMachineConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.rare.Rarity;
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

    public Gift choose(NewYearPlayer player) {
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
        Map<Rarity, List<GiftDefinition>> available = gifts.get().getGifts().stream()
                .filter(gift -> paperRarities.contains(gift.getRarity()))
                .filter(gift -> toys.get().getRarities().getOrDefault(gift.getRarity(), 0) > 0)
                .filter(gift -> gift.getLevels().stream().anyMatch(level -> levels.contains(level.getLevel())))
                .collect(Collectors.groupingBy(GiftDefinition::getRarity));
        if (availableToys.isEmpty() || available.isEmpty()) {
            return null;
        }

        double totalWeight = available.keySet().stream()
                .mapToDouble(rarity -> toys.get().getRarities().get(rarity)).sum();
        double roll = ThreadLocalRandom.current().nextDouble(totalWeight);
        Rarity rarity = null;
        for (Rarity candidate : Rarity.values()) {
            if (!available.containsKey(candidate)) {
                continue;
            }
            rarity = candidate;
            roll -= toys.get().getRarities().get(candidate);
            if (roll < 0) {
                break;
            }
        }
        List<GiftDefinition> definitions = available.get(rarity);
        GiftDefinition definition = definitions.get(ThreadLocalRandom.current().nextInt(definitions.size()));
        List<Integer> giftLevels = definition.getLevels().stream()
                .map(level -> level.getLevel()).filter(levels::contains).toList();

        Gift requirement = new Gift();
        requirement.setName(definition.getName());
        requirement.setDisplayName(definition.getDisplayName());
        requirement.setDisplay(definition.getModelDisplay().copy());
        requirement.setRarity(rarity);
        requirement.setToyRarity(rarity);
        requirement.setLevel(giftLevels.get(ThreadLocalRandom.current().nextInt(giftLevels.size())));
        GiftWrapping[] wrappings = GiftWrapping.assemblyTypes();
        requirement.setWrapping(wrappings[ThreadLocalRandom.current().nextInt(wrappings.length)]);
        if (gifts.get().getWrappingModels().get(requirement.getWrapping()) != null)
            requirement.setDisplay(gifts.get().getWrappingModels().get(requirement.getWrapping()).copy());
        return requirement;
    }
}
