package dev.jhonnik.newyear.toy.machine.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

    @NotNull
    private Duration freeTokenInterval = Duration.ofMinutes(10);

    @NotNull
    private Duration donateFreeTokenInterval = Duration.ofMinutes(5);

    @Min(0)
    private int initialFreeTokens = 1;

    @NotEmpty(message = "tokenPrices must contain a price for every toy machine level")
    private Map<Integer, BigNumber> tokenPrices = new HashMap<>();

    @Min(1)
    @Max(12)
    private int displayedToys = 8;

    @NotNull
    private Duration animationDuration = Duration.ofMillis(4500);

    @AssertTrue(message = "freeTokenInterval must be at least PT1S")
    public boolean isFreeTokenIntervalValid() {
        return freeTokenInterval == null || freeTokenInterval.compareTo(Duration.ofSeconds(1)) >= 0;
    }

    @AssertTrue(message = "donateFreeTokenInterval must be at least PT1S and shorter than freeTokenInterval")
    public boolean isDonateFreeTokenIntervalValid() {
        return donateFreeTokenInterval == null || freeTokenInterval == null
                || donateFreeTokenInterval.compareTo(Duration.ofSeconds(1)) >= 0
                    && donateFreeTokenInterval.compareTo(freeTokenInterval) < 0;
    }

    @AssertTrue(message = "tokenPrices must have positive integer levels and positive prices")
    public boolean isTokenPricesValid() {
        return tokenPrices == null || tokenPrices.entrySet().stream().allMatch(e -> e.getKey() != null
                && e.getKey() > 0 && e.getValue() != null && e.getValue().greaterThan(0));
    }

    @AssertTrue(message = "Every toyMachines[].level needs a price in tokenPrices; replace the old tokenPrice setting with tokenPrices")
    public boolean isMachineLevelPricesValid() {
        if (tokenPrices == null || tokenPrices.isEmpty() || toyMachines == null) {
            return true;
        }
        if (toyMachines.stream().anyMatch(Objects::isNull)) {
            return false;
        }
        List<Integer> missingLevels = toyMachines.stream().map(ToyMachineDefinition::getLevel)
                .distinct().filter(level -> !tokenPrices.containsKey(level)).sorted().toList();
        if (!missingLevels.isEmpty()) {
            log.error("Missing toy machine token prices. missingLevels={}, configuredLevels={}", missingLevels, tokenPrices.keySet());
        }
        return missingLevels.isEmpty();
    }

    @AssertTrue(message = "animationDuration must be between PT1S and PT15S")
    public boolean isAnimationDurationValid() {
        return animationDuration == null || animationDuration.compareTo(Duration.ofSeconds(1)) >= 0
                && animationDuration.compareTo(Duration.ofSeconds(15)) <= 0;
    }

    @Valid
    @NotEmpty
    private List<ToyMachineDefinition> toyMachines;

    public BigNumber tokenPrice(int level) {
        BigNumber price = tokenPrices.get(level);
        if (price == null) {
            throw new IllegalStateException("Не настроена цена жетона для уровня " + level);
        }
        return price;
    }

    public long freeTokenInterval(ToyMachineDefinition machine) {
        return (machine.getDonateProductId() != null && !machine.getDonateProductId().isBlank()
                ? donateFreeTokenInterval : freeTokenInterval).toMillis();
    }
}
