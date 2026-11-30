package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paint.config.PaintConfig;
import dev.jhonnik.newyear.paint.config.PaintDefinition;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.paper.config.PaperConfig;
import dev.jhonnik.newyear.paper.config.PaperDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftOrder;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftService;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaperCraftState;
import dev.jhonnik.newyear.wrappingpaper.config.WrappingPaperCraftRecipeDefinition;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.menu.exception.MenuException;
import dev.matswuuu.simulator.notification.NotificationService;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class WrappingPaperCraftMenu {

    private final Map<UUID, Integer> openedStationLevels = new ConcurrentHashMap<>();
    private final Map<UUID, WrappingPaperCraftMenuPayload> lastPayloads = new ConcurrentHashMap<>();
    private final WrappingPaperCraftService craftService;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    private final ConfigSupplier<PaintConfig> paintConfig;
    private final ConfigSupplier<PaperConfig> paperConfig;

    public WrappingPaperCraftMenu(
            WrappingPaperCraftService craftService,
            GameObjectService gameObjectService,
            MessageService messageService,
            ConfigSupplier<PaintConfig> paintConfig,
            ConfigSupplier<PaperConfig> paperConfig
    ) {
        this.craftService = craftService;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
        this.paintConfig = paintConfig;
        this.paperConfig = paperConfig;

        messageService.registerListener(NewYearChannel.CLOSE_WRAPPING_PAPER_CRAFT_MENU, String.class,
                (player, ignored) -> {
                    openedStationLevels.remove(player.getUniqueId());
                    lastPayloads.remove(player.getUniqueId());
                });

        messageService.registerListener(
                NewYearChannel.CREATE_WRAPPING_PAPER_CRAFT,
                CreateWrappingPaperCraftPayload.class,
                this::create
        );
    }

    public void open(NewYearPlayer player, int level) {
        openedStationLevels.put(player.getId(), level);
        long now = System.currentTimeMillis();
        craftService.process(player, now);

        WrappingPaperCraftMenuPayload payload = createPayload(player, level, now);
        messageService.send(player.getPlayer(), NewYearChannel.OPEN_WRAPPING_PAPER_CRAFT_MENU, payload);
        lastPayloads.put(player.getId(), payload);
    }

    private void create(Player bukkitPlayer, CreateWrappingPaperCraftPayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();
        if (player == null || payload == null) return;

        Integer level = openedStationLevels.get(player.getId());
        if (level == null) return;

        try {
            craftService.enqueue(player, payload.getResultName(), level, payload.getAmount());
        } catch (MenuException exception) {
            NotificationService.fail(player, exception.getMessage());
        } catch (IllegalArgumentException exception) {
            log.warn("Rejected wrapping paper craft request. playerId={}, resultName={}, level={}, reason={}",
                    player.getId(), payload.getResultName(), level, exception.getMessage());
        }

        open(player, level);
    }

    private WrappingPaperCraftMenuPayload createPayload(NewYearPlayer player, int level, long now) {
        List<WrappingPaperCraftRecipeView> recipes = craftService.getCraftConfig().get().getRecipes().stream()
                .map(recipe -> createRecipeView(player, recipe, level))
                .toList();

        WrappingPaperCraftState state = player.getWrappingPaperCrafts().get(level);
        if (state == null) {
            return new WrappingPaperCraftMenuPayload(level, now, 0, 0, 0, recipes, List.of());
        }

        List<WrappingPaperCraftOrderView> orders = state.getOrders().stream()
                .map(order -> createOrderView(player, order, state))
                .toList();

        return new WrappingPaperCraftMenuPayload(
                level, now, state.getActiveStartedAt(), state.getActiveFinishesAt(),
                craftService.getRemainingMillis(player, state, now), recipes, orders
        );
    }

    private WrappingPaperCraftRecipeView createRecipeView(NewYearPlayer player, WrappingPaperCraftRecipeDefinition recipe, int level) {
        WrappingPaper result = gameObjectService.create(recipe.getResultName());
        result.setLevel(level);
        result.setQuantity(new BigNumber(1));
        Paint paint = createPaint(result, level);
        Paper paper = createPaper(level);

        return new WrappingPaperCraftRecipeView(
                result,
                paint,
                paper,
                getPaintAmount(player, result, level),
                getPaperAmount(player, level),
                recipe.getPaintAmount(),
                recipe.getPaperAmount(),
                craftService.getCraftDurationMillis(player, recipe.getDuration().toMillis())
        );
    }

    private WrappingPaperCraftOrderView createOrderView(
            NewYearPlayer player,
            WrappingPaperCraftOrder order,
            WrappingPaperCraftState state
    ) {
        WrappingPaper result = gameObjectService.create(order.getResultName());

        result.setLevel(order.getLevel());
        result.setQuantity(order.getRemainingAmount());

        boolean active = !state.getOrders().isEmpty() && state.getOrders().getFirst() == order;

        long duration = active && state.getActiveFinishesAt() > 0
                ? Math.max(1L, state.getActiveFinishesAt() - state.getActiveStartedAt())
                : craftService.getCraftDurationMillis(player, order.getUnitDurationMillis());

        return new WrappingPaperCraftOrderView(
                result,
                order.getRemainingAmount(),
                duration,
                active
        );
    }

    private BigNumber getPaintAmount(NewYearPlayer player, WrappingPaper result, int level) {
        BigNumber total = BigNumber.ZERO;
        for (Paint paint : player.getInventory().getItems(Paint.class)) {
            if (paint.getRarity() != result.getRarity() || paint.getLevel() != level) continue;
            total = total.add(paint.getQuantity());
        }
        return total;
    }

    private BigNumber getPaperAmount(NewYearPlayer player, int level) {
        BigNumber total = BigNumber.ZERO;
        for (Paper paper : player.getInventory().getItems(Paper.class)) {
            if (paper.getLevel() != level) continue;
            total = total.add(paper.getQuantity());
        }
        return total;
    }

    private Paint createPaint(WrappingPaper result, int level) {
        PaintDefinition definition = paintConfig.get()
                .getPaints()
                .stream()
                .filter(paint -> paint.getRarity() == result.getRarity())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Paint definition not found for rarity "
                                + result.getRarity()
                ));

        Paint paint = gameObjectService.create(definition.getName());
        paint.setLevel(level);
        paint.setQuantity(new BigNumber(1));

        return paint;
    }

    private Paper createPaper(int level) {
        PaperDefinition definition = paperConfig.get()
                .getPapers()
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Paper definition not found"
                ));

        Paper paper = gameObjectService.create(definition.getName());
        paper.setLevel(level);
        paper.setQuantity(new BigNumber(1));

        return paper;
    }

    public void refreshOpenedMenus() {
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Integer> entry : openedStationLevels.entrySet()) {
            Player bukkitPlayer = Bukkit.getPlayer(entry.getKey());

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                openedStationLevels.remove(entry.getKey());
                lastPayloads.remove(entry.getKey());
                continue;
            }

            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null) {
                openedStationLevels.remove(entry.getKey());
                lastPayloads.remove(entry.getKey());
                continue;
            }

            WrappingPaperCraftMenuPayload payload = createPayload(player, entry.getValue(), now);
            if (payload.equals(lastPayloads.get(entry.getKey()))) continue;

            messageService.send(
                    bukkitPlayer,
                    NewYearChannel.UPDATE_WRAPPING_PAPER_CRAFT_MENU,
                    payload
            );
            lastPayloads.put(entry.getKey(), payload);
        }
    }
}
