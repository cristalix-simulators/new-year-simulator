package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.util.TimeUtils;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.AbstractTextInput;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.InputTextUpdateEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.concurrent.TimeUnit;

public class WrappingPaperCraftMenu extends AbstractMenu {

    private static final double INSET = 14;
    private static final double LEFT_WIDTH = 530;
    private static final double RIGHT_WIDTH = 540;
    private static final double CONTENT_HEIGHT = 616;

    private static final double LEFT_CONTENT_WIDTH = LEFT_WIDTH - INSET * 2;

    private static final V3 RECIPE_BUTTON_SIZE = new V3(94, 86);
    private static final V3 QUEUE_ROW_SIZE = new V3(RIGHT_WIDTH - INSET * 2 - 14, 58);

    private final Map<String, WrappingPaperCraftRecipeView> currentRecipes = new HashMap<>();

    private List<Object> renderedRecipeKey;
    private List<Object> renderedQueueKey;
    private List<Object> selectedPreviewKey;

    private final HorizontalLayout recipeButtons = new HorizontalLayout().setSpacing(6);
    private final CompoundDisplay selectedPaperDisplay = new CompoundDisplay().setSize(new V3(78, 78)).setOriginAndAlign(Relative.LEFT);
    private final Text selectedRarityText = new Text().setScale(0.9).setColor(NewYearMenuTheme.TITLE);
    private final Text selectedNameText = new Text().setScale(1.14);
    private final Text selectedDescriptionText = new Text().setScale(0.9).setColor(NewYearMenuTheme.MUTED).setClientAutoSkip(220);
    private final Input amountInput = new Input()
            .setPlaceholder("Введите количество")
            .setMaxLength(12)
            .setFilter(AbstractTextInput.NUMBERS_FILTER)
            .setTextColor(Palette.WHITE)
            .setFocusedTextColor(Palette.WHITE)
            .setColor(NewYearMenuTheme.CARD);

    private final Text paintRequirementText = new Text();
    private final Text paperRequirementText = new Text();
    private final Text unitDurationText = new Text().setColor(NewYearMenuTheme.MUTED);
    private final Text batchDurationText = new Text().setColor(NewYearMenuTheme.MUTED);

    private final Button enqueueButton = new Button("Добавить в очередь  →").setButtonColorInstant(NewYearMenuTheme.PRIMARY);
    private final Text queueStatusText = new Text().setScale(1.14);
    private final Text queueCountText = new Text();
    private final Text queueTimeText = new Text();

    private final CarvedRectangle activeCraft = new CarvedRectangle().setSize(new V3(RIGHT_WIDTH - INSET * 2, 82)).setCarveSize(2).setColor(Palette.GREEN_62);
    private final CompoundDisplay activeDisplay = new CompoundDisplay().setSize(new V3(50, 50)).setPos(new V3(12, 0)).setOriginAndAlign(Relative.LEFT);
    private final Text activeNameText = new Text().setScale(1);
    private final Text activeDescriptionText = new Text().setScale(0.86).setColor(NewYearMenuTheme.MUTED);
    private final Text activeTimeText = new Text().setScale(1.12);

    private final VerticalScrollView<VerticalLayout> queueScroll = new VerticalScrollView<>(VerticalLayout.class).setSize(new V3(RIGHT_WIDTH - INSET * 2 - 14, 245));
    private final Map<String, Button> recipeButtonByName = new HashMap<>();

    private WrappingPaperCraftMenuPayload payload;
    private WrappingPaperCraftRecipeView selectedRecipe;
    private Button selectedRecipeButton;
    private BigNumber selectedAmount = new BigNumber(1);

    private long payloadReceivedAt;
    private long nextClockUpdateAt;

    public WrappingPaperCraftMenu() {
        NewYearTooltips.item(selectedNameText, () -> selectedRecipe == null ? null : selectedRecipe.getResult());
        NewYearTooltips.item(selectedPaperDisplay, () -> selectedRecipe == null ? null : selectedRecipe.getResult());
        NewYearTooltips.item(paintRequirementText, () -> selectedRecipe == null ? null : selectedRecipe.getPaint());
        NewYearTooltips.item(paperRequirementText, () -> selectedRecipe == null ? null : selectedRecipe.getPaper());
        NewYearTooltips.text(enqueueButton, this::getEnqueueTooltip);
        recipeButtons.setSizeX(LEFT_WIDTH - INSET * 2);

        queueScroll.getLayout().setSpacing(8);

        createActiveCraft();

        amountInput.setSize(new V3(LEFT_CONTENT_WIDTH, 38));
        amountInput.registerEvent(InputTextUpdateEvent.class, event -> {
            String rawAmount = event.getText();

            if (rawAmount.isEmpty()) {
                return;
            }

            try {
                BigNumber amount = new BigNumber(Double.parseDouble(rawAmount));

                if (amount.greaterThan(0)) {
                    setAmountFromInput(amount);
                }
            } catch (NumberFormatException ignored) {
            }
        });

        double amountButtonWidth = (LEFT_CONTENT_WIDTH - 8) / 3;

        Button decreaseButton = createAmountButton("−1", () ->
                setAmount(selectedAmount.subtract(1))
        ).setSize(new V3(amountButtonWidth, 34));

        Button increaseButton = createAmountButton("+1", () ->
                setAmount(selectedAmount.add(1))
        ).setSize(new V3(amountButtonWidth, 34));

        Button maxButton = createAmountButton("Максимум", this::setMaxAmount)
                .setSize(new V3(amountButtonWidth, 34));

        NewYearTooltips.text(
                decreaseButton,
                "Уменьшить количество\n§7Создать на одну бумагу меньше."
        );
        NewYearTooltips.text(
                increaseButton,
                "Увеличить количество\n§7Создать на одну бумагу больше."
        );
        NewYearTooltips.text(
                maxButton,
                "Максимальное количество\n§7Рассчитать количество по доступным ингредиентам."
        );

        NewYearTooltips.text(
                unitDurationText,
                "Время одной бумаги\n§7Длительность создания одной единицы."
        );
        NewYearTooltips.text(
                batchDurationText,
                "Время партии\n§7Длительность создания выбранного количества."
        );
        NewYearTooltips.text(
                queueTimeText,
                "Время очереди\n§7Оставшееся время выполнения всей очереди."
        );

        HorizontalLayout amountControls = new HorizontalLayout().setSpacing(4)
                .addChild(decreaseButton, increaseButton, maxButton);

        double quickButtonWidth = (LEFT_CONTENT_WIDTH - 18) / 4;

        HorizontalLayout quickAmounts = new HorizontalLayout().setSpacing(6)
                .addChild(
                        createQuickAmountButton(1).setSize(new V3(quickButtonWidth, 30)),
                        createQuickAmountButton(5).setSize(new V3(quickButtonWidth, 30)),
                        createQuickAmountButton(10).setSize(new V3(quickButtonWidth, 30)),
                        createQuickAmountButton(25).setSize(new V3(quickButtonWidth, 30))
                );

        VerticalLayout selectedInfo = new VerticalLayout().setSpacing(5).setPos(new V3(94, 0))
                .addChild(selectedRarityText, selectedNameText, selectedDescriptionText);

        Container selectedPreview = new Container().setSize(new V3(LEFT_WIDTH - INSET * 2, 86))
                .addChild(selectedPaperDisplay, selectedInfo);

        VerticalLayout amountSection = new VerticalLayout().setSpacing(7)
                .addChild(
                        getTitleElement("Количество", LEFT_CONTENT_WIDTH),
                        amountInput,
                        amountControls,
                        quickAmounts
                );

        VerticalLayout ingredientsSection = new VerticalLayout().setSpacing(7)
                .addChild(
                        getTitleElement("Ингредиенты для партии", LEFT_WIDTH - INSET * 2),
                        createIngredientRow("Краска", paintRequirementText),
                        createIngredientRow("Бумага", paperRequirementText)
                );

        VerticalLayout durationSection = new VerticalLayout().setSpacing(7)
                .addChild(createDurationRow("Одна бумага", unitDurationText), createDurationRow("Вся партия", batchDurationText));

        enqueueButton.setSize(new V3(LEFT_WIDTH - INSET * 2, 38))
                .registerEvent(ButtonLeftActionEvent.class, event -> enqueue());

        Container recipeArea = new Container()
                .setSize(new V3(LEFT_CONTENT_WIDTH, RECIPE_BUTTON_SIZE.getY()))
                .addChild(recipeButtons);

        UIHintElement recipeHint = new UIHintElement("recipe", recipeArea)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ на бумагу, которую хотите изготовить")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement amountHint = new UIHintElement("amount", amountSection)
                .setText("@color@Укажите размер партии в поле или используйте кнопки количества")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement ingredientsHint = new UIHintElement("ingredients", ingredientsSection)
                .setText("@color@Здесь показано, сколько краски и обычной бумаги потребуется для партии")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        UIHintElement enqueueHint = new UIHintElement("enqueue", enqueueButton)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ, чтобы добавить выбранную партию в очередь")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout leftContent = new VerticalLayout().setSpacing(12).setPos(new V3(INSET, INSET))
                .addChild(
                        getTitleElement("Выбери бумагу", LEFT_WIDTH - INSET * 2),
                        recipeHint,
                        createSeparator(LEFT_WIDTH - INSET * 2),
                        selectedPreview,
                        amountHint,
                        ingredientsHint,
                        durationSection
                );

        enqueueHint
                .setOverrideOrigin(Relative.BOTTOM)
                .setOverrideAlign(Relative.BOTTOM)
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM);

        CarvedRectangle leftPanel = new CarvedRectangle()
                .setSize(new V3(LEFT_WIDTH, CONTENT_HEIGHT))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(leftContent, enqueueHint);

        VerticalLayout queueMetrics = new VerticalLayout().setSpacing(4)
                .addChild(queueCountText, queueTimeText);

        UIHintElement queueHint = new UIHintElement("queue", new Wrapper(queueScroll))
                .setText("@color@Здесь показана очередь изготовления. " + "Выше можно посмотреть текущую работу и время до завершения")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout rightContent = new VerticalLayout().setSpacing(12).setPos(new V3(INSET, INSET))
                .addChild(
                        getTitleElement("Производство", RIGHT_WIDTH - INSET * 2),
                        queueStatusText,
                        queueMetrics,
                        activeCraft,
                        getTitleElement("Очередь создания", RIGHT_WIDTH - INSET * 2),
                        queueHint
                );

        CarvedRectangle rightPanel = new CarvedRectangle().setSize(new V3(RIGHT_WIDTH, CONTENT_HEIGHT)).setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL).setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(rightContent);

        HorizontalLayout body = new HorizontalLayout().setSpacing(14).addChild(leftPanel, rightPanel);

        getRootElement().addChild(body);
        setHeader("Упаковочная бумага");
        registerEvent(PreTickEvent.class, event -> updateTimers());
        renderEmptyState();

        TutorialSequence sequence = new TutorialSequence("new-year-wrapping-paper");
        sequence.addHint(
                recipeHint,
                amountHint,
                ingredientsHint,
                enqueueHint,
                queueHint
        );
        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    private void setAmountFromInput(BigNumber amount) {
        selectedAmount = amount;
        updateRecipeDetails();
    }

    public void setPayload(WrappingPaperCraftMenuPayload payload, String selectedResultName, BigNumber amount) {
        this.payload = payload;
        this.payloadReceivedAt = System.currentTimeMillis();
        this.nextClockUpdateAt = 0;

        rebuildRecipes(selectedResultName);
        setAmount(amount == null ? new BigNumber(1) : amount);
        rebuildQueue();
        updateTimers();
    }

    public String getSelectedResultName() {
        return selectedRecipe == null ? null : selectedRecipe.getResult().getName();
    }

    public BigNumber getSelectedAmount() {
        return selectedAmount;
    }

    private List<Object> paperVisualKey(WrappingPaper paper) {
        return Arrays.<Object>asList(
                paper.getName(),
                paper.getDisplayName(),
                paper.getDescription(),
                paper.getRarity(),
                paper.getLevel()
        );
    }

    private void rebuildRecipes(String selectedResultName) {
        currentRecipes.clear();

        List<Object> nextKey = new ArrayList<>();
        WrappingPaperCraftRecipeView first = null;

        if (payload != null && payload.getRecipes() != null) {
            for (WrappingPaperCraftRecipeView recipe : payload.getRecipes()) {
                String name = recipe.getResult().getName();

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
                    recipeButtonByName.put(recipe.getResult().getName(), button);
                }
            }

            renderedRecipeKey = nextKey;
        }

        if (first == null) {
            selectedRecipeButton = null;
            selectedPreviewKey = null;
            renderEmptyState();
            return;
        }

        WrappingPaperCraftRecipeView selected = currentRecipes.get(selectedResultName);

        if (selected == null) {
            selected = first;
        }

        selectRecipe(recipeButtonByName.get(selected.getResult().getName()), selected);
    }

    private Button createRecipeButton(WrappingPaperCraftRecipeView recipe) {
        WrappingPaper paper = recipe.getResult();

        CompoundDisplay display = new CompoundDisplay().setSize(new V3(48, 48)).setPos(new V3(0, 10)).setOriginAndAlign(Relative.TOP).apply(paper);
        Text name = new Text(paper.getRarity().getColoredDisplayName()).setScale(0.66).setPos(new V3(0, -7)).setOriginAndAlign(Relative.BOTTOM);

        Button button = new Button()
                .setSize(RECIPE_BUTTON_SIZE)
                .setButtonColorInstant(NewYearMenuTheme.SELECTABLE)
                .addChild(display, name);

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

    private void selectRecipe(Button button, WrappingPaperCraftRecipeView recipe) {
        if (selectedRecipeButton != button) {
            if (selectedRecipeButton != null) {
                selectedRecipeButton.setActiveInstant(true);
            }

            selectedRecipeButton = button;
            selectedRecipeButton.setActiveInstant(false);
        }

        selectedRecipe = recipe;

        WrappingPaper paper = recipe.getResult();
        List<Object> nextPreviewKey = paperVisualKey(paper);

        if (!Objects.equals(selectedPreviewKey, nextPreviewKey)) {
            selectedPaperDisplay.reset();
            selectedPaperDisplay.apply(paper);

            selectedRarityText.setValue(paper.getRarity().getColoredDisplayName() + "  Уровень " + paper.getLevel());

            selectedNameText.setValue(paper.getDisplayName());

            selectedDescriptionText.setValue(paper.getDescription() == null ? "" : paper.getDescription());

            selectedPreviewKey = nextPreviewKey;
        }

        updateRecipeDetails();
    }

    private void setAmount(BigNumber amount) {
        if (amount == null || !amount.greaterThan(0)) {
            amount = new BigNumber(1);
        }

        selectedAmount = amount;
        amountInput.setText(String.valueOf(selectedAmount.toLong()), false);

        updateRecipeDetails();
    }

    private void setMaxAmount() {
        if (selectedRecipe == null) {
            return;
        }

        BigNumber byPaint = selectedRecipe.getPaintInInventory().divide(selectedRecipe.getPaintPerUnit()).floor();
        BigNumber byPaper = selectedRecipe.getPaperInInventory().divide(selectedRecipe.getPaperPerUnit()).floor();
        BigNumber maximum = byPaint.lessThan(byPaper) ? byPaint : byPaper;

        if (maximum.greaterThan(0)) {
            setAmount(maximum);
        }
    }

    private void updateRecipeDetails() {
        if (selectedRecipe == null) {
            return;
        }

        BigNumber requiredPaint = selectedAmount
                .multiply(selectedRecipe.getPaintPerUnit());

        BigNumber requiredPaper = selectedAmount
                .multiply(selectedRecipe.getPaperPerUnit());

        boolean enoughPaint = selectedRecipe.getPaintInInventory()
                .greaterThanOrEqual(requiredPaint);

        boolean enoughPaper = selectedRecipe.getPaperInInventory()
                .greaterThanOrEqual(requiredPaper);

        boolean canCraft = enoughPaint && enoughPaper;

        amountInput.setTextColor(canCraft ? Palette.GREEN_LIGHT : Palette.RED_LIGHT);
        amountInput.setFocusedTextColor(canCraft ? Palette.GREEN_LIGHT : Palette.RED_LIGHT);

        paintRequirementText.setValue(
                selectedRecipe.getPaint().getDisplayName() + (enoughPaint ? " §a" : " §c") + selectedRecipe.getPaintInInventory().getFormatted() + "§7 / " + requiredPaint.getFormatted()
        );

        paperRequirementText.setValue(
                selectedRecipe.getPaper().getDisplayName() + (enoughPaper ? " §a" : " §c") + selectedRecipe.getPaperInInventory().getFormatted() + "§7 / " + requiredPaper.getFormatted()
        );

        unitDurationText.setValue(formatTime(selectedRecipe.getUnitDurationMillis()));
        batchDurationText.setValue(formatTime(
                saturatingMultiply(
                        selectedRecipe.getUnitDurationMillis(),
                        selectedAmount.toLong()
                )
        ));

        enqueueButton.setActiveInstant(canCraft);

        enqueueButton.setText(
                canCraft
                        ? "Добавить в очередь  →"
                        : "Не хватает ингредиентов"
        );
    }

    private void enqueue() {
        if (selectedRecipe == null || !enqueueButton.isActive()) {
            return;
        }

        enqueueButton.setActiveInstant(false);
        enqueueButton.setText("Добавляем...");

        MessageService.get().sendJson(
                NewYearChannel.CREATE_WRAPPING_PAPER_CRAFT,
                new CreateWrappingPaperCraftPayload(selectedRecipe.getResult().getName(), selectedAmount)
        );
    }

    private String getEnqueueTooltip() {
        if (selectedRecipe == null) {
            return "Нет доступной бумаги";
        }
        boolean enoughPaint = selectedRecipe.getPaintInInventory()
                .greaterThanOrEqual(selectedAmount.multiply(selectedRecipe.getPaintPerUnit()));
        boolean enoughPaper = selectedRecipe.getPaperInInventory()
                .greaterThanOrEqual(selectedAmount.multiply(selectedRecipe.getPaperPerUnit()));
        return enoughPaint && enoughPaper
                ? "Добавить в очередь\n§7Создать " + selectedAmount.getFormatted() + " шт. обёрточной бумаги."
                : "Не хватает ингредиентов\n§7Уменьшите количество или соберите ресурсы.";
    }

    private void rebuildQueue() {
        List<Object> nextQueueKey = new ArrayList<>();

        if (payload != null && payload.getOrders() != null) {
            for (WrappingPaperCraftOrderView order : payload.getOrders()) {
                nextQueueKey.add(Arrays.<Object>asList(
                        paperVisualKey(order.getResult()),
                        order.getAmount().getFormatted(),
                        order.getUnitDurationMillis(),
                        order.isActive()
                ));
            }
        }

        if (Objects.equals(renderedQueueKey, nextQueueKey)) {
            return;
        }

        renderedQueueKey = nextQueueKey;

        queueScroll.clearChildren();

        if (payload == null || payload.getOrders() == null || payload.getOrders().isEmpty()) {
            queueStatusText.setValue("Очередь свободна");
            queueCountText.setValue("Осталось создать: §f0 шт.");
            queueTimeText.setValue("До конца очереди: §f00:00");
            activeCraft.setEnabled(false);
            return;
        }

        BigNumber totalAmount = BigNumber.ZERO;
        for (WrappingPaperCraftOrderView order : payload.getOrders()) {
            totalAmount = totalAmount.add(order.getAmount());
            queueScroll.addChild(createQueueRow(order));
        }

        queueStatusText.setValue("Бумага создаётся");
        queueCountText.setValue("Осталось создать: §f" + totalAmount.getFormatted() + " шт.");
        activeCraft.setEnabled(true);

        WrappingPaperCraftOrderView activeOrder = payload.getOrders().stream()
                .filter(WrappingPaperCraftOrderView::isActive)
                .findFirst()
                .orElse(payload.getOrders().get(0));

        renderActiveOrder(activeOrder);
    }

    private CarvedRectangle createQueueRow(WrappingPaperCraftOrderView order) {
        WrappingPaper paper = order.getResult();

        CompoundDisplay display = new CompoundDisplay().setSize(new V3(42, 42)).setPos(new V3(10, 4)).setOriginAndAlign(Relative.LEFT).apply(paper);
        Text name = new Text(paper.getDisplayName() + " §7×" + order.getAmount().getFormatted()).setScale(0.92);
        Text level = new Text("Уровень " + paper.getLevel() + (order.isActive() ? " · текущая партия" : " · в очереди")).setScale(0.76).setColor(NewYearMenuTheme.MUTED);

        VerticalLayout text = new VerticalLayout().setSpacing(3).setPos(new V3(54, 0)).setOriginAndAlign(Relative.LEFT).addChild(name, level);

        CarvedRectangle row = new CarvedRectangle()
                .setSize(QUEUE_ROW_SIZE)
                .setCarveSize(2)
                .setColor(order.isActive() ? Palette.GREEN_62 : NewYearMenuTheme.CARD)
                .addChild(display, text);

        NewYearTooltips.item(
                row,
                paper
        );

        return row;
    }

    private void createActiveCraft() {
        activeCraft.addChild(activeDisplay);

        VerticalLayout info = new VerticalLayout().setSpacing(4).setPos(new V3(74, 0)).setOriginAndAlign(Relative.LEFT).addChild(activeNameText, activeDescriptionText);
        activeTimeText.setPos(new V3(-14, 0)).setOriginAndAlign(Relative.RIGHT);

        activeCraft.addChild(info, activeTimeText);
    }

    private void renderActiveOrder(WrappingPaperCraftOrderView order) {
        WrappingPaper paper = order.getResult();

        NewYearTooltips.item(
                activeNameText,
                paper
        );
        NewYearTooltips.item(activeDisplay, paper);

        activeDisplay.reset();
        activeDisplay.apply(paper);

        activeNameText.setValue(paper.getDisplayName());
        activeDescriptionText.setValue("Создаётся · Уровень " + paper.getLevel());
    }

    private CarvedRectangle createIngredientRow(String title, Text value) {
        Text titleText = new Text(title).setScale(0.92).setPos(new V3(10, 0)).setOriginAndAlign(Relative.LEFT);
        value.setScale(0.88).setPos(new V3(-10, 0)).setOriginAndAlign(Relative.RIGHT);

        return new CarvedRectangle()
                .setSize(new V3(LEFT_WIDTH - INSET * 2, 34))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .addChild(titleText, value);
    }

    private Container createDurationRow(String title, Text value) {
        Text titleText = new Text(title).setScale(0.88).setColor(NewYearMenuTheme.MUTED).setPos(new V3(0, 0)).setOriginAndAlign(Relative.LEFT);
        value.setPos(new V3(0, 0)).setOriginAndAlign(Relative.RIGHT);

        return new Container().setSize(new V3(LEFT_WIDTH - INSET * 2, 18)).addChild(titleText, value);
    }

    private Button createAmountButton(String text, Runnable action) {
        Button button = new Button(text).setSize(new V3(32, 32)).setButtonColor(NewYearMenuTheme.NEUTRAL);
        button.registerEvent(ButtonLeftActionEvent.class, event -> action.run());
        return button;
    }

    private Button createQuickAmountButton(int amount) {
        Button button = new Button(amount + " шт.")
                .setButtonColor(NewYearMenuTheme.NEUTRAL);

        button.getTextElement().setScale(0.82);
        button.registerEvent(
                ButtonLeftActionEvent.class,
                event -> setAmount(new BigNumber(amount))
        );

        NewYearTooltips.text(
                button,
                "Количество " + amount + "\n§7Установить размер партии."
        );

        return button;
    }

    private Rectangle createSeparator(double width) {
        return new Rectangle().setSize(new V3(width, 2)).setColor(NewYearMenuTheme.BORDER);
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
        long totalRemaining = Math.max(0L, payload.getRemainingMillis() - elapsed);

        queueTimeText.setValue("До конца очереди: §f" + formatTime(totalRemaining));

        long activeRemaining = Math.max(0L, payload.getActiveFinishesAt() - payload.getServerTimeMillis() - elapsed);
        activeTimeText.setValue(formatTime(activeRemaining));
    }

    private void renderEmptyState() {
        selectedRecipe = null;
        selectedPaperDisplay.reset();
        selectedRarityText.setValue("");
        selectedNameText.setValue("Нет доступной бумаги");
        selectedDescriptionText.setValue("");

        paintRequirementText.setValue("");
        paperRequirementText.setValue("");

        unitDurationText.setValue("-");
        batchDurationText.setValue("-");

        enqueueButton.setText("Недоступно");
        enqueueButton.setActiveInstant(false);

        queueStatusText.setValue("Очередь свободна");
        queueCountText.setValue("Осталось создать: §f0 шт.");
        queueTimeText.setValue("До конца очереди: §f00:00");

        activeCraft.setEnabled(false);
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

    private String formatTime(long millis) {
        if (millis <= 0) {
            return "00:00";
        }
        return TimeUtils.formatDuration(TimeUnit.MILLISECONDS, millis);
    }
}
