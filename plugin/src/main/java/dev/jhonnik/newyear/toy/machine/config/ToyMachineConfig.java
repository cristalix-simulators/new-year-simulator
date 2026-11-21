package dev.jhonnik.newyear.toy.machine.config;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Data
@Slf4j
public class ToyMachineConfig {

    @NotEmpty(message = "toyPrices must contain a price for every toy machine level")
    private Map<Integer, BigNumber> toyPrices = new HashMap<>();

    @NotNull
    private Map<Rarity, Double> regularRarityChances = new HashMap<>();

    @NotNull
    private Map<Rarity, Double> donateRarityChances = new HashMap<>();

    @NotNull
    private Duration animationDuration = Duration.ofMillis(4500);

    @NotNull
    private Duration freeSpinCooldown = Duration.ofMinutes(5);

    @AssertTrue(message = "toyPrices must have positive integer levels and positive prices")
    public boolean isToyPricesValid() {
        return toyPrices == null || toyPrices.entrySet().stream().allMatch(e -> e.getKey() != null
                && e.getKey() > 0 && e.getValue() != null && e.getValue().greaterThan(0));
    }

    @AssertTrue(message = "Toy machine rarity chances must be greater than 0 and at most 100")
    public boolean isRarityChancesValid() {
        return validRarityChances(regularRarityChances) && validRarityChances(donateRarityChances);
    }

    private static boolean validRarityChances(Map<Rarity, Double> chances) {
        return chances == null || chances.values().stream()
                .allMatch(value -> value != null && value > 0 && value <= 100);
    }

    @AssertTrue(message = "Every toyMachines[].level needs a price in toyPrices")
    public boolean isMachineLevelPricesValid() {
        if (toyPrices == null || toyPrices.isEmpty() || toyMachines == null) {
            return true;
        }
        if (toyMachines.stream().anyMatch(Objects::isNull)) {
            return false;
        }
        List<Integer> missingLevels = toyMachines.stream().map(ToyMachineDefinition::getLevel)
                .distinct().filter(level -> !toyPrices.containsKey(level)).sorted().toList();
        if (!missingLevels.isEmpty()) {
            log.error("Missing toy machine toy prices. missingLevels={}, configuredLevels={}", missingLevels, toyPrices.keySet());
        }
        return missingLevels.isEmpty();
    }

    @AssertTrue(message = "animationDuration must be between PT1S and PT15S")
    public boolean isAnimationDurationValid() {
        return animationDuration == null || animationDuration.compareTo(Duration.ofSeconds(1)) >= 0
                && animationDuration.compareTo(Duration.ofSeconds(15)) <= 0;
    }

    @AssertTrue(message = "freeSpinCooldown must be at least PT0.001S")
    public boolean isFreeSpinCooldownValid() {
        return freeSpinCooldown == null || freeSpinCooldown.compareTo(Duration.ofMillis(1)) >= 0;
    }

    @NotEmpty
    private List<@Valid ToyMachineDefinition> toyMachines;

    public BigNumber toyPrice(int level) {
        BigNumber price = toyPrices.get(level);
        if (price == null) {
            throw new IllegalStateException(SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_CONFIG_PRICE_NOT_CONFIGURED, level));
        }
        return price;
    }
}
