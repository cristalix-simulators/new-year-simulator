package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.message.MessageService;
import dev.xdark.clientapi.gui.Screen;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class WrappingPaperCraftMenu extends AbstractMenu {

    @Override
    public void close(Screen screen) {
        super.close(screen);
        MessageService.get().sendJson(NewYearChannel.CLOSE_WRAPPING_PAPER_CRAFT_MENU, "");
    }

    private static final double INSET = 14;
    private static final double LEFT_WIDTH = 530;
    private static final double RIGHT_WIDTH = 540;
    private static final double CONTENT_HEIGHT = 546;

    private static final double LEFT_CONTENT_WIDTH = LEFT_WIDTH - INSET * 2;

    private static final V3 RECIPE_BUTTON_SIZE = new V3(94, 86);
    private static final V3 QUEUE_ROW_SIZE = new V3(
            RIGHT_WIDTH - INSET * 2 - 14, 64);

    private final Map<String, WrappingPaperCraftRecipeView> currentRecipes = new HashMap<>();
    private final HorizontalLayout recipeButtons = new HorizontalLayout().setSpacing(
            6);
    private final AmountInput amountInput = new AmountInput() {

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
            super.render(partialTicks, mouseX, mouseY);
            BigNumber amount = getAmount();
            if (amount.greaterThan(0) && !amount.equals(selectedAmount)) {
                selectedAmount = amount;
                updateRecipeDetails();
            }
        }

    };
    private final Text paintNameText = new Text();
    private final Text paperNameText = new Text();
    private final Text paintRequirementText = new Text();
    private final Text paperRequirementText = new Text();
    private final Text unitDurationText = new Text();
    private final Text batchDurationText = new Text();
    private final Button enqueueButton = new Button().setButtonColorInstant(
            NewYearMenuTheme.PRIMARY);
    private final Text emptyQueueText = new Text(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_QUEUE_EMPTY)
            .setScale(1.55)
            .setColor(NewYearMenuTheme.MUTED)
            .setOriginAndAlign(Relative.CENTER);
    private final VerticalLayout rightContent = new VerticalLayout();
    private final Text queueCountText = new Text();
    private final Text queueTimeText = new Text();
    private final CarvedRectangle activeCraft = new CarvedRectangle()
            .setSize(new V3(RIGHT_WIDTH - INSET * 2, 82))
            .setColor(Palette.GREEN_62);
    private final CompoundDisplay activeDisplay = new CompoundDisplay()
            .setSize(new V3(50, 50))
            .setPos(new V3(12, 0))
            .setOriginAndAlign(Relative.LEFT);
    private final Text activeNameText = new Text();
    private final Text activeDescriptionText = new Text().setColor(
            NewYearMenuTheme.MUTED);
    private final Text activeTimeText = new Text();
    private final VerticalScrollView<VerticalLayout> queueScroll = new VerticalScrollView<>(VerticalLayout.class)
            .setSize(new V3(RIGHT_WIDTH - INSET * 2 - 14, 245));
    private final Map<String, Button> recipeButtonByName = new HashMap<>();
    private List<Object> renderedRecipeKey;
    private List<Object> renderedQueueKey;
    private WrappingPaperCraftMenuPayload payload;
    private WrappingPaperCraftRecipeView selectedRecipe;
    private Button selectedRecipeButton;
    private BigNumber selectedAmount = new BigNumber(1);

    private long payloadReceivedAt;
    private long nextClockUpdateAt;

    public WrappingPaperCraftMenu() {
        NewYearTooltips.item(paintRequirementText,
                () -> selectedRecipe ==
                        null ? null : selectedRecipe.getPaint());
        NewYearTooltips.item(paperRequirementText,
                () -> selectedRecipe ==
                        null ? null : selectedRecipe.getPaper());
        NewYearTooltips.item(paintNameText,
                () -> selectedRecipe ==
                        null ? null : selectedRecipe.getPaint());
        NewYearTooltips.item(paperNameText,
                () -> selectedRecipe ==
                        null ? null : selectedRecipe.getPaper());
        NewYearTooltips.text(enqueueButton, this::getEnqueueTooltip);
        recipeButtons.setSizeX(LEFT_WIDTH - INSET * 2);

        queueScroll
                .getLayout()
                .setSpacing(8);

        createActiveCraft();

        amountInput.setMin(new BigNumber(1));
        amountInput.setMax(new BigNumber(1));
        amountInput.setSize(new V3(LEFT_CONTENT_WIDTH, 38));

        NewYearTooltips.text(unitDurationText,
                NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_UNIT_TIME_TOOLTIP);
        NewYearTooltips.text(batchDurationText,
                NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_BATCH_TIME_TOOLTIP);
        NewYearTooltips.text(queueTimeText,
                NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_QUEUE_TIME_TOOLTIP);

        VerticalLayout amountSection = new VerticalLayout()
                .setSpacing(7)
                .addChild(getTitleElement("i18n.simulator.shop.quantity_tooltip", LEFT_CONTENT_WIDTH),
                        amountInput);

        VerticalLayout ingredientsSection = new VerticalLayout()
                .setSpacing(7)
                .addChild(getTitleElement(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_BATCH_INGREDIENTS,
                                LEFT_WIDTH - INSET * 2),
                        createIngredientRow(paintNameText,
                                paintRequirementText),
                        createIngredientRow(paperNameText,
                                paperRequirementText));

        VerticalLayout durationRows = new VerticalLayout()
                .setSpacing(7)
                .addChild(createDurationRow(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_ONE_PAPER, unitDurationText),
                        createDurationRow(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_WHOLE_BATCH, batchDurationText));

        BlockElement<VerticalLayout> durationSection = getBlock(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_CRAFT_TIME, LEFT_CONTENT_WIDTH, durationRows);

        enqueueButton
                .setSize(new V3(LEFT_WIDTH - INSET * 2, 38))
                .registerEvent(ButtonLeftActionEvent.class, event -> enqueue());

        Container recipeArea = new Container()
                .setSize(new V3(LEFT_CONTENT_WIDTH, RECIPE_BUTTON_SIZE.getY()))
                .addChild(recipeButtons);

        UIHintElement recipeHint = new UIHintElement("recipe", recipeArea)
                .setText(
                        NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TUTORIAL_SELECT)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement amountHint = new UIHintElement("amount", amountSection)
                .setText(
                        NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TUTORIAL_AMOUNT)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement ingredientsHint = new UIHintElement("ingredients",
                ingredientsSection)
                .setText(
                        NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TUTORIAL_INGREDIENTS)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement enqueueHint = new UIHintElement("enqueue", enqueueButton)
                .setText(
                        NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TUTORIAL_ADD)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout leftContent = new VerticalLayout()
                .setSpacing(12)
                .setPos(new V3(INSET, INSET))
                .addChild(getTitleElement(NewYearI18n.COMMON_PAPER_LOWER, LEFT_WIDTH - INSET * 2),
                        recipeHint,
                        amountHint,
                        ingredientsHint,
                        durationSection);

        enqueueHint
                .setOverrideOrigin(Relative.BOTTOM)
                .setOverrideAlign(Relative.BOTTOM)
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM);

        CarvedRectangle leftPanel = new CarvedRectangle()
                .setSize(new V3(LEFT_WIDTH, CONTENT_HEIGHT))
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(leftContent, enqueueHint);

        VerticalLayout queueMetrics = new VerticalLayout()
                .setSpacing(4)
                .addChild(createValueRow(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_REMAINING, queueCountText, RIGHT_WIDTH - INSET * 2),
                        createValueRow(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_UNTIL_QUEUE_END, queueTimeText, RIGHT_WIDTH - INSET * 2));

        rightContent
                .setSpacing(12)
                .setPos(new V3(INSET, INSET))
                .addChild(getTitleElement(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_PRODUCTION,
                                RIGHT_WIDTH - INSET * 2),
                        queueMetrics,
                        activeCraft,
                        getTitleElement(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_CRAFT_QUEUE,
                                RIGHT_WIDTH - INSET * 2));

        double queueScrollHeight = CONTENT_HEIGHT - INSET * 2 - rightContent.getSizeY() - rightContent.getSpacing();
        queueScroll.setSize(new V3(queueScroll.getSizeX(), Math.max(0, queueScrollHeight)));

        UIHintElement queueHint = new UIHintElement("queue",
                new Wrapper(queueScroll))
                .setText(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TUTORIAL_QUEUE)
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        rightContent.addChild(queueHint);

        CarvedRectangle rightPanel = new CarvedRectangle()
                .setSize(new V3(RIGHT_WIDTH, CONTENT_HEIGHT))
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(rightContent, emptyQueueText);

        HorizontalLayout body = new HorizontalLayout()
                .setSpacing(14)
                .addChild(leftPanel, rightPanel);

        getRootElement().addChild(body);
        setHeader(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_TITLE);
        registerEvent(PreTickEvent.class, event -> updateTimers());
        renderEmptyState();
        setQueueEmpty(true);

        TutorialSequence sequence = new TutorialSequence(
                "new-year-wrapping-paper");
        sequence.addHint(recipeHint,
                amountHint,
                ingredientsHint,
                enqueueHint,
                queueHint);
        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    public void setPayload(WrappingPaperCraftMenuPayload payload,
                           String selectedResultName, BigNumber amount) {
        this.payload = payload;
        this.payloadReceivedAt = System.currentTimeMillis();
        this.nextClockUpdateAt = 0;

        rebuildRecipes(selectedResultName);
        setAmount(amount == null ? new BigNumber(1) : amount);
        rebuildQueue();
        updateTimers();
    }

    public String getSelectedResultName() {
        return selectedRecipe == null ? null : selectedRecipe
                .getResult()
                .getName();
    }

    public BigNumber getSelectedAmount() {
        return selectedAmount;
    }

    private List<Object> paperVisualKey(WrappingPaper paper) {
        return Arrays.asList(paper.getName(),
                paper.getDisplayName(),
                paper.getDescription(),
                paper.getRarity(),
                paper.getLevel());
    }

    private void rebuildRecipes(String selectedResultName) {
        currentRecipes.clear();

        List<Object> nextKey = new ArrayList<>();
        WrappingPaperCraftRecipeView first = null;

        if (payload != null && payload.getRecipes() != null) {
            for (WrappingPaperCraftRecipeView recipe : payload.getRecipes()) {
                String name = recipe
                        .getResult()
                        .getName();

                currentRecipes.put(name, recipe);
                nextKey.add(paperVisualKey(recipe.getResult()));

                if (first == null) {
                    first = recipe;
                }
            }
        }

        if (!Objects.equals(renderedRecipeKey, nextKey)) {
            recipeButtons.clearChildren();
            recipeButtonByName.clear();
            selectedRecipeButton = null;

            if (payload != null && payload.getRecipes() != null) {
                for (WrappingPaperCraftRecipeView recipe : payload.getRecipes()) {
                    Button button = createRecipeButton(recipe);

                    recipeButtons.addChild(button);
                    recipeButtonByName.put(recipe
                            .getResult()
                            .getName(), button);
                }
            }

            renderedRecipeKey = nextKey;
        }

        if (first == null) {
            selectedRecipeButton = null;
            renderEmptyState();
            return;
        }

        WrappingPaperCraftRecipeView selected = currentRecipes.get(
                selectedResultName);

        if (selected == null) {
            selected = first;
        }

        selectRecipe(recipeButtonByName.get(selected
                .getResult()
                .getName()), selected);
    }

    private Button createRecipeButton(WrappingPaperCraftRecipeView recipe) {
        WrappingPaper paper = recipe.getResult();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(56, 56))
                .setOriginAndAlign(Relative.CENTER)
                .apply(paper);

        Button button = new Button()
                .setSize(RECIPE_BUTTON_SIZE)
                .setButtonColorInstant(NewYearMenuTheme.SELECTABLE)
                .setOutlineGradientHeight(0.6)
                .setOutlineGradientColor(HasRarityElement.fromRarity(paper.getRarity()))
                .addChild(display);

        String recipeName = paper.getName();

        NewYearTooltips.item(button, () -> {
            WrappingPaperCraftRecipeView current = currentRecipes.get(recipeName);

            return current == null ? null : current.getResult();
        });

        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            WrappingPaperCraftRecipeView current = currentRecipes.get(recipeName);

            if (current != null) {
                selectRecipe(button, current);
            }
        });

        return button;
    }

    private void selectRecipe(Button button,
                              WrappingPaperCraftRecipeView recipe) {
        if (selectedRecipeButton != button) {
            if (selectedRecipeButton != null) {
                selectedRecipeButton.setActiveInstant(true);
            }

            selectedRecipeButton = button;
            selectedRecipeButton.setActiveInstant(false);
        }

        selectedRecipe = recipe;

        amountInput.setMax(getMaxAmount(recipe));
        setAmount(selectedAmount);
    }

    private void setAmount(BigNumber amount) {
        if (amount == null || !amount.greaterThan(0)) {
            amount = new BigNumber(1);
        }

        amountInput.setAmount(amount);
        selectedAmount = amountInput.getAmount();

        updateRecipeDetails();
    }

    private BigNumber getMaxAmount(WrappingPaperCraftRecipeView recipe) {
        BigNumber byPaint = recipe
                .getPaintInInventory()
                .divide(recipe.getPaintPerUnit())
                .floor();
        BigNumber byPaper = recipe
                .getPaperInInventory()
                .divide(recipe.getPaperPerUnit())
                .floor();
        BigNumber maximum = byPaint.lessThan(byPaper) ? byPaint : byPaper;

        return maximum.atLeast(new BigNumber(1));
    }

    private void updateRecipeDetails() {
        if (selectedRecipe == null) {
            return;
        }

        BigNumber requiredPaint = selectedAmount.multiply(selectedRecipe.getPaintPerUnit());

        BigNumber requiredPaper = selectedAmount.multiply(selectedRecipe.getPaperPerUnit());

        boolean enoughPaint = selectedRecipe
                .getPaintInInventory()
                .greaterThanOrEqual(requiredPaint);

        boolean enoughPaper = selectedRecipe
                .getPaperInInventory()
                .greaterThanOrEqual(requiredPaper);

        boolean canCraft = enoughPaint && enoughPaper;

        paintNameText.setValue(selectedRecipe
                .getPaint()
                .getDisplayName());
        paintRequirementText.setValue((enoughPaint ? "§a" : "§c") +
                selectedRecipe
                        .getPaintInInventory()
                        .getFormatted() + "§7 / " +
                requiredPaint.getFormatted());

        paperNameText.setValue(selectedRecipe
                .getPaper()
                .getDisplayName());
        paperRequirementText.setValue((enoughPaper ? "§a" : "§c") +
                selectedRecipe
                        .getPaperInInventory()
                        .getFormatted() + "§7 / " +
                requiredPaper.getFormatted());

        unitDurationText.setValue(TimeUtils.formatDuration(TimeUnit.MILLISECONDS,
                selectedRecipe.getUnitDurationMillis()));
        batchDurationText.setValue(TimeUtils.formatDuration(TimeUnit.MILLISECONDS,
                saturatingMultiply(selectedRecipe.getUnitDurationMillis(),
                        selectedAmount.toLong())));

        enqueueButton.setButtonColorInstant(canCraft ? NewYearMenuTheme.PRIMARY : AbstractMenu.DANGER_BUTTON);
        enqueueButton.setText(canCraft ? NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_ADD_TO_QUEUE : NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_NOT_ENOUGH_INGREDIENTS);
        enqueueButton.setActiveInstant(canCraft);
    }

    private void enqueue() {
        if (selectedRecipe == null || !enqueueButton.isActive()) {
            return;
        }

        enqueueButton.setActiveInstant(false);

        MessageService
                .get()
                .sendJson(NewYearChannel.CREATE_WRAPPING_PAPER_CRAFT,
                        new CreateWrappingPaperCraftPayload(selectedRecipe
                                .getResult()
                                .getName(), selectedAmount));
    }

    private String getEnqueueTooltip() {
        if (selectedRecipe == null) {
            return NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_NO_PAPER;
        }
        boolean enoughPaint = selectedRecipe
                .getPaintInInventory()
                .greaterThanOrEqual(selectedAmount.multiply(selectedRecipe.getPaintPerUnit()));
        boolean enoughPaper = selectedRecipe
                .getPaperInInventory()
                .greaterThanOrEqual(selectedAmount.multiply(selectedRecipe.getPaperPerUnit()));
        return enoughPaint && enoughPaper ? SimulatorI18n.of(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_ADD_TO_QUEUE_TOOLTIP, selectedAmount.getFormatted()) : NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_NOT_ENOUGH_INGREDIENTS_TOOLTIP;
    }

    private void rebuildQueue() {
        List<Object> nextQueueKey = new ArrayList<>();

        if (payload != null && payload.getOrders() != null) {
            for (WrappingPaperCraftOrderView order : payload.getOrders()) {
                nextQueueKey.add(Arrays.asList(paperVisualKey(order.getResult()),
                        order
                                .getAmount()
                                .getFormatted(),
                        order.getUnitDurationMillis(),
                        order.isActive()));
            }
        }

        if (Objects.equals(renderedQueueKey, nextQueueKey)) {
            return;
        }

        renderedQueueKey = nextQueueKey;

        queueScroll.clearChildren();

        if (payload == null || payload.getOrders() == null || payload
                .getOrders()
                .isEmpty()) {
            setQueueEmpty(true);
            return;
        }

        setQueueEmpty(false);

        BigNumber totalAmount = BigNumber.ZERO;
        for (WrappingPaperCraftOrderView order : payload.getOrders()) {
            totalAmount = totalAmount.add(order.getAmount());
            queueScroll.addChild(createQueueRow(order));
        }

        queueCountText.setValue(SimulatorI18n.of(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_PIECES, totalAmount.getFormatted()));

        WrappingPaperCraftOrderView activeOrder = payload
                .getOrders()
                .stream()
                .filter(WrappingPaperCraftOrderView::isActive)
                .findFirst()
                .orElse(payload
                        .getOrders()
                        .get(0));

        renderActiveOrder(activeOrder);
    }

    private CarvedRectangle createQueueRow(WrappingPaperCraftOrderView order) {
        WrappingPaper paper = order.getResult();

        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(48, 48))
                .setPos(new V3(8, 0))
                .setOriginAndAlign(Relative.LEFT)
                .apply(paper);
        Text name = new Text(paper.getDisplayName());
        Text quantityText = new Text("§7x" + order.getAmount().getFormatted())
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);
        String levelLabel = SimulatorI18n.of(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_LEVEL, paper.getLevel());
        String status = order.isActive()
                ? NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_CURRENT_BATCH_SUFFIX
                : NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_QUEUED_SUFFIX;
        Text level = new Text(TextUtil.getLocalizedText(levelLabel) + TextUtil.getLocalizedText(status))
                .setColor(NewYearMenuTheme.MUTED);

        VerticalLayout text = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(display.getPosX() + display.getSizeX() + 10, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(name, level);

        CarvedRectangle row = new CarvedRectangle()
                .setSize(QUEUE_ROW_SIZE)
                .setColor(order.isActive() ? Palette.GREEN_62 : NewYearMenuTheme.CARD)
                .addChild(display, quantityText, text);

        NewYearTooltips.item(row, paper);

        return row;
    }

    private void createActiveCraft() {
        activeCraft.addChild(activeDisplay);

        VerticalLayout info = new VerticalLayout()
                .setSpacing(4)
                .setPos(new V3(74, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(activeNameText, activeDescriptionText);
        activeTimeText
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT);

        activeCraft.addChild(info, activeTimeText);
    }

    private void renderActiveOrder(WrappingPaperCraftOrderView order) {
        WrappingPaper paper = order.getResult();

        NewYearTooltips.item(activeNameText, paper);
        NewYearTooltips.item(activeDisplay, paper);

        activeDisplay.reset();
        activeDisplay.apply(paper);

        activeNameText.setValue(paper.getDisplayName());
        activeDescriptionText.setValue(SimulatorI18n.of(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_CRAFTING_LEVEL, paper.getLevel()));
    }

    private CarvedRectangle createIngredientRow(Text titleText, Text value) {
        titleText
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        value
                .setPos(new V3(-10, 0))
                .setOriginAndAlign(Relative.RIGHT);

        return new CarvedRectangle()
                .setSize(new V3(LEFT_WIDTH - INSET * 2, 34))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(titleText, value);
    }

    private Container createDurationRow(String title, Text value) {
        return createValueRow(title, value, LEFT_CONTENT_WIDTH);
    }

    private Container createValueRow(String title, Text value, double width) {
        Text titleText = new Text(title)
                .setOriginAndAlign(Relative.LEFT);
        value.setOriginAndAlign(Relative.RIGHT);

        return new Container()
                .setSize(new V3(width, 18))
                .addChild(titleText, value);
    }

    private void updateTimers() {
        if (payload == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (now < nextClockUpdateAt) {
            return;
        }

        nextClockUpdateAt = now + 1_000L;
        long elapsed = Math.max(0L, now - payloadReceivedAt);
        long totalRemaining = Math.max(0L,
                payload.getRemainingMillis() - elapsed);

        queueTimeText.setValue(TimeUtils.formatDuration(TimeUnit.MILLISECONDS, totalRemaining));

        long activeRemaining = Math.max(0L,
                payload.getActiveFinishesAt() - payload.getServerTimeMillis() -
                        elapsed);
        activeTimeText.setValue(TimeUtils.formatDuration(TimeUnit.MILLISECONDS,
                activeRemaining));
    }

    private void renderEmptyState() {
        selectedRecipe = null;

        paintNameText.setValue(NewYearI18n.WRAPPINGPAPER_WRAPPING_PAPER_CRAFT_MENU_PAINT);
        paperNameText.setValue(NewYearI18n.COMMON_PAPER);
        paintRequirementText.setValue("");
        paperRequirementText.setValue("");

        unitDurationText.setValue("-");
        batchDurationText.setValue("-");

        enqueueButton.setText("i18n.simulator.common.unavailable");
        enqueueButton.setActiveInstant(false);
    }

    private void setQueueEmpty(boolean empty) {
        rightContent.setEnabled(!empty);
        emptyQueueText.setEnabled(empty);
    }

    private long saturatingMultiply(long first, long second) {
        if (first <= 0 || second <= 0) {
            return 0;
        }
        if (first > Long.MAX_VALUE / second) {
            return Long.MAX_VALUE;
        }
        return first * second;
    }

}
