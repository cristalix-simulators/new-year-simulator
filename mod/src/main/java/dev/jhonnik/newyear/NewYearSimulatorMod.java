package dev.jhonnik.newyear;

import dev.jhonnik.newyear.admin.ModelPreviewer;
import dev.jhonnik.newyear.daynight.DayNightHud;
import dev.jhonnik.newyear.elf.menu.ElfMenuManager;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.visual.FlowerVisualManager;
import dev.jhonnik.newyear.fortune.FortuneWheelManager;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonData;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonManager;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenuManager;
import dev.jhonnik.newyear.gift.delivery.*;
import dev.jhonnik.newyear.gift.delivery.order.menu.OrdersMenuManager;
import dev.jhonnik.newyear.gift.storage.GiftStorageMenuManager;
import dev.jhonnik.newyear.gift.storage.GiftStorageVisualData;
import dev.jhonnik.newyear.gift.storage.visual.GiftStorageVisualManager;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeMenuManager;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.patron.PatronManager;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.jhonnik.newyear.player.inventory.GiftPage;
import dev.jhonnik.newyear.player.inventory.NewYearSettingsPage;
import dev.jhonnik.newyear.player.inventory.ResourcePage;
import dev.jhonnik.newyear.player.inventory.ToyPage;
import dev.jhonnik.newyear.recycler.RecyclerBarData;
import dev.jhonnik.newyear.recycler.RecyclerBarManager;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuManager;
import dev.jhonnik.newyear.santa.roll.SantaRollManager;
import dev.jhonnik.newyear.santa.visual.SantaVisualData;
import dev.jhonnik.newyear.santa.visual.SantaVisualManager;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeMenuManager;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.machine.ToyMachineVisualData;
import dev.jhonnik.newyear.toy.machine.ToyMachineVisualManager;
import dev.jhonnik.newyear.tree.TreeAttackInput;
import dev.jhonnik.newyear.tree.TreeProgressHud;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonData;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonManager;
import dev.jhonnik.newyear.wrappingpaper.menu.WrappingPaperCraftMenuManager;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetDefinition;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.pet.PetService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.InventoryPage;
import dev.matswuuu.simulator.player.OtherItemsPage;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.visual.VisualObjectService;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.AbstractScrollView;

public final class NewYearSimulatorMod extends SimulatorMod {

    private DayNightHud dayNightHud;

    @Override
    public String getBindCategory() {
        return "New Year Simulator";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();

        registerBean(new NewYearMenuTheme());
        registerBean(new PetService());
        registerBean(new ModelPreviewer());

        VisualObjectService visualObjectService = getBean(VisualObjectService.class);

        TopHudVisibility visibility = new TopHudVisibility(getBean(HudService.class).getTopHud());

        dayNightHud = registerBean(new DayNightHud());

        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObjectDefinition.REGISTRY.registerSubtype(Pet.TYPE, PetDefinition.class);
        GameObjectDefinition.REGISTRY.registerSubtype(Aura.TYPE, AuraDefinition.class);

        GameObject.REGISTRY.registerSubtype(Flower.TYPE, Flower.class);
        GameObject.REGISTRY.registerSubtype(Wood.TYPE, Wood.class);
        GameObject.REGISTRY.registerSubtype(Gift.TYPE, Gift.class);
        GameObject.REGISTRY.registerSubtype(Tool.TYPE, Tool.class);
        GameObject.REGISTRY.registerSubtype(Paint.TYPE, Paint.class);
        GameObject.REGISTRY.registerSubtype(Paper.TYPE, Paper.class);
        GameObject.REGISTRY.registerSubtype(WrappingPaper.TYPE, WrappingPaper.class);
        GameObject.REGISTRY.registerSubtype(Toy.TYPE, Toy.class);

        RecyclerBarManager recyclerBarManager = registerBean(new RecyclerBarManager());
        visualObjectService.registerVisualType(RecyclerBarData.TYPE, RecyclerBarData.class);
        visualObjectService.registerManager(recyclerBarManager);

        GiftStorageVisualManager giftStorageVisualManager = registerBean(new GiftStorageVisualManager(visibility));
        visualObjectService.registerVisualType(
                GiftStorageVisualData.TYPE,
                GiftStorageVisualData.class
        );

        visualObjectService.registerManager(giftStorageVisualManager);

        registerBean(new ToolUpgradeMenuManager());
        registerBean(new WrappingPaperCraftMenuManager());
        registerBean(new GiftStorageMenuManager());
        registerBean(new GiftCraftMenuManager());
        registerBean(new ElfMenuManager());
        registerBean(new GiftUpgradeMenuManager());
        registerBean(new FortuneWheelManager());
        registerBean(new PatronManager());

        WrappingPaperCraftButtonManager wrappingPaperCraftButtonManager = registerBean(new WrappingPaperCraftButtonManager());
        visualObjectService.registerVisualType(
                WrappingPaperCraftButtonData.TYPE,
                WrappingPaperCraftButtonData.class
        );
        visualObjectService.registerManager(wrappingPaperCraftButtonManager);

        GiftCraftButtonManager giftCraftButtonManager = registerBean(new GiftCraftButtonManager());
        visualObjectService.registerVisualType(
                GiftCraftButtonData.TYPE,
                GiftCraftButtonData.class
        );
        visualObjectService.registerManager(giftCraftButtonManager);

        registerBean(new TreeAttackInput());
        registerBean(new TreeProgressHud(visibility));

        FlowerVisualManager flowerVisualManager = registerBean(new FlowerVisualManager(visibility));
        visualObjectService.registerVisualType(FlowerVisualData.TYPE, FlowerVisualData.class);
        visualObjectService.registerManager(flowerVisualManager);

        ToyMachineVisualManager toyMachineVisualManager = registerBean(new ToyMachineVisualManager(visibility));
        visualObjectService.registerVisualType(ToyMachineVisualData.TYPE, ToyMachineVisualData.class);
        visualObjectService.registerManager(toyMachineVisualManager);

        SantaRollManager santaRollManager = registerBean(new SantaRollManager());
        SantaBagMenuManager santaBagMenuManager = registerBean(new SantaBagMenuManager());
        SantaVisualManager santaVisualManager = registerBean(
                new SantaVisualManager(santaBagMenuManager, visibility, santaRollManager)
        );

        visualObjectService.registerVisualType(SantaVisualData.TYPE, SantaVisualData.class);
        visualObjectService.registerManager(santaVisualManager);

        GiftSelectionManager giftSelectionManager = registerBean(new GiftSelectionManager());
        GiftHeldRenderer giftHeldRenderer = registerBean(new GiftHeldRenderer(giftSelectionManager));
        registerBean(new GiftVisualManager(giftSelectionManager, giftHeldRenderer));
        GiftThrowManager giftThrowManager = registerBean(
                new GiftThrowManager(giftSelectionManager, giftHeldRenderer, santaVisualManager)
        );

        GiftThrowTrajectory giftThrowTrajectory = new GiftThrowTrajectory(giftThrowManager);
        registerBean(giftThrowTrajectory);
        registerBean(new GiftThrowHud(giftSelectionManager, giftThrowManager, giftThrowTrajectory));

        registerBean(new OrdersMenuManager());
    }

    @Override
    public void onLoad() {
        super.onLoad();
    }

    @Override
    public void init() {
        super.init();

        NewYearTooltips.init();

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();

        inventoryMenu.addPage(new GiftPage(inventoryMenu, getBean(GiftSelectionManager.class)));
        inventoryMenu.addPage(new ResourcePage(inventoryMenu));
        inventoryMenu.addPage(new ToyPage(inventoryMenu));
        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new OtherItemsPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
        inventoryMenu.addPage(new NewYearSettingsPage(inventoryMenu));

        getBean(FortuneWheelManager.class).attach(inventoryMenu);

        NewYearTooltips.apply(
                inventoryMenu.getRootElement(),
                NewYearTooltips.Style.CHRISTMAS_2
        );

        HudService hudService = getBean(HudService.class);

        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, NewYearTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, NewYearTexture.INVENTORY_BIND)
                .addValueElement(0, NewYearTooltips.text(
                        new ValueElement<>("rebirth", "\uE0CE", "Перерождения"),
                        "Перерождения",
                        true
                ))
                .addValueElement(0, NewYearTooltips.text(
                        new ValueElement<>("snowflakes", "\uE3C5", "Снежинки"),
                        "Снежинки",
                        true
                ))
                .addValueElement(1, NewYearTooltips.text(
                        new ValueElement<>("money", "\uE108", "Деньги"),
                        "Деньги",
                        true
                ));


        TopHud topHud = hudService.getTopHud()
                .addValueElements(
                        NewYearTooltips.text(
                                new ValueElement<>(
                                        "playtime",
                                        "\uE0C3",
                                        "Время, проведенное в игре",
                                        true
                                ),
                                "Время, проведенное в игре",
                                true
                        ),
                        NewYearTooltips.text(
                                new ValueElement<>(
                                        "top",
                                        "\uE120",
                                        "Ваше место в топе",
                                        true
                                ),
                                "Ваше место в топе",
                                true
                        ),
                        dayNightHud.getElement()
                );

        hudService.registerHudUpdater(
                "money",
                BigNumber.class,
                value -> mainHud.updateText(
                        "money",
                        value,
                        ValueElement.NUMBER,
                        ValueElement.NUMBER_DIFF
                )
        );

        hudService.registerHudUpdater(
                "rebirth",
                int.class,
                value -> mainHud.updateText(
                        "rebirth",
                        String.valueOf(value)
                )
        );

        hudService.registerHudUpdater(
                "snowflakes",
                BigNumber.class,
                value -> mainHud.updateText(
                        "snowflakes",
                        value,
                        ValueElement.NUMBER,
                        ValueElement.NUMBER_DIFF
                )
        );

        hudService.registerHudUpdater(
                "playtime",
                String.class,
                value -> topHud.updateText("playtime", value)
        );

        hudService.registerHudUpdater(
                "top",
                String.class,
                value -> topHud.updateText("top", value)
        );

        NewYearTooltips.apply(
                mainHud,
                NewYearTooltips.Style.CHRISTMAS_4
        );

        NewYearTooltips.apply(
                topHud,
                NewYearTooltips.Style.CHRISTMAS_4
        );

        getBean(SantaRollManager.class).attach(topHud);
    }

    @Override
    protected void registerBinds() {
        super.registerBinds();
    }

    private void increaseInventoryHeight(
            InventoryMenu menu,
            InventoryPage[] pages,
            double extraHeight
    ) {
        HorizontalLayout body =
                menu.getRootElement().getChildren(HorizontalLayout.class).get(0);

        VerticalLayout left = (VerticalLayout) body.getChild(0);
        CarvedRectangle leftBackground = (CarvedRectangle) left.getChild(0);
        CarvedRectangle rightBackground = (CarvedRectangle) body.getChild(1);

        leftBackground.setSizeY(leftBackground.getSizeY() + extraHeight);
        rightBackground.setSizeY(rightBackground.getSizeY() + extraHeight);

        for (InventoryPage page : pages) {
            page.setSizeY(page.getSizeY() + extraHeight);

            for (AbstractElement<?> child : page.getChildren()) {
                if (child instanceof AbstractScrollView) {
                    child.setSizeY(child.getSizeY() + extraHeight);
                }
            }
        }
    }
}
