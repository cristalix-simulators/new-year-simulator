package dev.jhonnik.newyear.wrappingpaper;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.guide.FirstGiftGuide;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftConfig;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftRecipeDefinition;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;

public class WrappingPaperCraftService {

    private static final int MAX_COMPLETIONS_PER_PROCESS = 500;

    @Getter
    private final ConfigSupplier<WrappingPaperCraftConfig> craftConfig;
    private final GameObjectService gameObjectService;
    @Getter
    private final NewYearPlayerService playerService;
    private final NewYearStatService newYearStatService;

    public WrappingPaperCraftService(
            ConfigSupplier<WrappingPaperCraftConfig> craftConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            NewYearStatService newYearStatService
    ) {
        this.craftConfig = craftConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.newYearStatService = newYearStatService;
    }

    public void enqueue(
            NewYearPlayer player,
            String resultName,
            int level,
            BigNumber amount
    ) {
        if (level < 1 || amount == null || !amount.greaterThan(BigNumber.ZERO)) {
            throw new IllegalArgumentException("Invalid craft request");
        }

        long now = System.currentTimeMillis();
        process(player, now);

        WrappingPaperCraftRecipeDefinition recipe = requireRecipe(resultName);
        WrappingPaperDefinition result = requireDefinition(resultName);
        if (FirstGiftGuide.isStage(player, "wrapping-paper")
                && (level != 1 || result.getRarity() != Rarity.COMMON
                || amount.compareTo(new BigNumber(1)) != 0)) {
            throw new MenuException(NewYearI18n.WRAPPINGPAPER_TUTORIAL_FIRST_WRAPPING);
        }

        Paint paint = findPaint(player, result.getRarity(), level);
        Paper paper = findPaper(player, level);

        BigNumber requiredPaint = amount.multiply(recipe.getPaintAmount());
        BigNumber requiredPaper = amount.multiply(recipe.getPaperAmount());

        if (paint == null || paint.getQuantity().lessThan(requiredPaint)) {
            throw new MenuException(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_NOT_ENOUGH_INGREDIENTS);
        }

        if (paper == null || paper.getQuantity().lessThan(requiredPaper)) {
            throw new MenuException(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_NOT_ENOUGH_INGREDIENTS);
        }

        takeQuantity(player, paint, requiredPaint);
        takeQuantity(player, paper, requiredPaper);

        WrappingPaperCraftOrder order = new WrappingPaperCraftOrder();
        order.setResultName(resultName);
        order.setLevel(level);
        order.setRemainingAmount(amount);
        order.setUnitDurationMillis(recipe.getDuration().toMillis());

        WrappingPaperCraftState state = player.getWrappingPaperCrafts()
                .computeIfAbsent(level, ignored -> new WrappingPaperCraftState());

        WrappingPaperCraftOrder last = state.getOrders().isEmpty()
                ? null
                : state.getOrders().getLast();

        if (last != null
                && last.getResultName().equals(resultName)
                && last.getLevel() == level
                && last.getUnitDurationMillis() == order.getUnitDurationMillis()) {
            last.setRemainingAmount(last.getRemainingAmount().add(amount));
        } else {
            state.getOrders().add(order);
        }

        startNextIfNeeded(player, state, now);
    }

    public void tick() {
        long now = System.currentTimeMillis();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player != null) {
                process(player, now);
            }
        }
    }

    public void process(NewYearPlayer player, long now) {
        for (WrappingPaperCraftState state : player.getWrappingPaperCrafts().values()) {
            process(player, state, now);
        }
    }

    private void process(NewYearPlayer player, WrappingPaperCraftState state, long now) {
        startNextIfNeeded(player, state, now);

        int completed = 0;

        while (state.getActiveFinishesAt() > 0
                && state.getActiveFinishesAt() <= now
                && completed < MAX_COMPLETIONS_PER_PROCESS) {
            if (state.getOrders().isEmpty()) {
                state.setActiveStartedAt(0);
                state.setActiveFinishesAt(0);
                break;
            }

            WrappingPaperCraftOrder active = state.getOrders().getFirst();
            long completedAt = state.getActiveFinishesAt();

            state.getReadyOutputs().merge(
                    active.getResultName() + ":" + active.getLevel(),
                    new BigNumber(1),
                    BigNumber::add
            );

            active.setRemainingAmount(active.getRemainingAmount().subtract(1));

            if (!active.getRemainingAmount().greaterThan(BigNumber.ZERO)) {
                state.getOrders().removeFirst();
            }

            state.setActiveStartedAt(0);
            state.setActiveFinishesAt(0);

            startNextIfNeeded(player, state, completedAt);
            completed++;
        }

        flushReadyOutputs(player, state);
    }

    public long getCraftDurationMillis(NewYearPlayer player, long baseDurationMillis) {
        return newYearStatService.getDurationMillis(
                player,
                baseDurationMillis,
                NewYearStat.PAPER_PRODUCTION_SPEED
        );
    }

    public long getRemainingMillis(NewYearPlayer player, WrappingPaperCraftState state, long now) {
        double result = 0;

        for (int index = 0; index < state.getOrders().size(); index++) {
            WrappingPaperCraftOrder order = state.getOrders().get(index);
            double count = order.getRemainingAmount().toDouble();

            if (index == 0 && state.getActiveFinishesAt() > 0) {
                count = Math.max(0, count - 1);
            }

            result += count * getCraftDurationMillis(player, order.getUnitDurationMillis());
        }

        if (state.getActiveFinishesAt() > 0) {
            result += Math.max(0, state.getActiveFinishesAt() - now);
        }

        return !Double.isFinite(result) || result >= Long.MAX_VALUE
                ? Long.MAX_VALUE
                : Math.max(0, (long) result);
    }

    private WrappingPaperCraftRecipeDefinition requireRecipe(String resultName) {
        return craftConfig.get()
                .getRecipes()
                .stream()
                .filter(recipe -> recipe.getResultName().equals(resultName))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Unknown wrapping paper recipe: " + resultName
                        )
                );
    }

    private Paint findPaint(NewYearPlayer player, Rarity rarity, int level) {
        return player.getInventory()
                .getItems(Paint.class)
                .stream()
                .filter(paint -> paint.getRarity() == rarity)
                .filter(paint -> paint.getLevel() == level)
                .findFirst()
                .orElse(null);
    }

    private Paper findPaper(NewYearPlayer player, int level) {
        return player.getInventory()
                .getItems(Paper.class)
                .stream()
                .filter(paper -> paper.getLevel() == level)
                .findFirst()
                .orElse(null);
    }

    private void takeQuantity(
            NewYearPlayer player,
            NewYearResourceObject resource,
            BigNumber amount
    ) {
        resource.setQuantity(resource.getQuantity().subtract(amount));

        if (!resource.getQuantity().greaterThan(BigNumber.ZERO)) {
            playerService.takeItem(player, resource);
        }
    }

    private void startNextIfNeeded(NewYearPlayer player, WrappingPaperCraftState state, long startsAt) {
        if (state.getActiveFinishesAt() > 0 || state.getOrders().isEmpty()) {
            return;
        }

        WrappingPaperCraftOrder active = state.getOrders().getFirst();

        long duration = getCraftDurationMillis(player, active.getUnitDurationMillis());

        state.setActiveStartedAt(startsAt);
        state.setActiveFinishesAt(saturatedAdd(startsAt, duration));
    }

    private boolean flushReadyOutputs(
            NewYearPlayer player,
            WrappingPaperCraftState state
    ) {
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

            String resultName = separator < 0
                    ? key
                    : key.substring(0, separator);

            int level = WrappingPaperCraftState.outputLevel(key);

            WrappingPaper existing = player.getInventory()
                    .getItems(WrappingPaper.class)
                    .stream()
                    .filter(paper -> paper.getName().equals(resultName))
                    .filter(paper -> paper.getLevel() == level)
                    .findFirst()
                    .orElse(null);

            if (existing != null) {
                existing.setQuantity(existing.getQuantity().add(quantity));
                iterator.remove();
                changed = true;
                continue;
            }

            WrappingPaper paper = createWrappingPaper(resultName, level);
            paper.setQuantity(quantity);

            if (playerService.addItem(player, paper)) {
                iterator.remove();
                changed = true;
            }
        }

        return changed;
    }

    private long saturatedAdd(long first, long second) {
        try {
            return Math.addExact(first, second);
        } catch (ArithmeticException exception) {
            return Long.MAX_VALUE;
        }
    }

    private WrappingPaperDefinition requireDefinition(String resultName) {
        return gameObjectService.requireDefinition(resultName);
    }

    private WrappingPaper createWrappingPaper(String resultName, int level) {
        WrappingPaper paper = gameObjectService.create(resultName);
        paper.setLevel(level);
        return paper;
    }
}
