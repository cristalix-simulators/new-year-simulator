package dev.jhonnik.newyear;

import dev.jhonnik.newyear.NewYearResource;
import dev.jhonnik.newyear.artifact.Artifact;
import dev.jhonnik.newyear.artifact.ArtifactPage;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.abuse.AbuseInviteHud;
import dev.jhonnik.newyear.abuse.AbuseRollHud;
import dev.jhonnik.newyear.abuse.AbuseRouletteItem;
import dev.jhonnik.newyear.player.inventory.NewYearOtherItemsPage;
import dev.matswuuu.simulator.settings.KeyBind;
import org.lwjgl.input.Keyboard;
import dev.jhonnik.newyear.cat.CatManager;
import dev.jhonnik.newyear.daynight.DayNightHud;
import dev.jhonnik.newyear.weather.SnowfallRenderer;
import dev.jhonnik.newyear.elf.menu.ElfMenuManager;
import dev.jhonnik.newyear.flower.Flower;
import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.visual.FlowerBloomVisual;
import dev.jhonnik.newyear.abuse.AbuseBannerData;
import dev.jhonnik.newyear.abuse.banner.AbuseBannerManager;
import dev.jhonnik.newyear.flower.visual.FlowerVisualManager;
import dev.jhonnik.newyear.fortune.FortuneWheelManager;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonData;
import dev.jhonnik.newyear.gift.craft.button.GiftCraftButtonManager;
import dev.jhonnik.newyear.gift.craft.menu.GiftCraftMenuManager;
import dev.jhonnik.newyear.gift.GiftReservations;
import dev.jhonnik.newyear.gift.sleigh.SleighManager;
import dev.jhonnik.newyear.gift.sleigh.SleighStationData;
import dev.jhonnik.newyear.gift.upgrade.GiftUpgradeMenuManager;
import dev.jhonnik.newyear.glossary.ToyGlossaryPage;
import dev.jhonnik.newyear.paint.Paint;
import dev.jhonnik.newyear.paper.Paper;
import dev.jhonnik.newyear.patron.PatronManager;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.jhonnik.newyear.player.inventory.GiftPage;
import dev.jhonnik.newyear.player.inventory.NewYearSettingsPage;
import dev.jhonnik.newyear.player.inventory.ToyPage;
import dev.jhonnik.newyear.recycler.RecyclerBarData;
import dev.jhonnik.newyear.recycler.RecyclerBarManager;
import dev.jhonnik.newyear.recycler.RecyclerPlateHintHandler;
import dev.jhonnik.newyear.resource.ResourcePickupHud;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuManager;
import dev.jhonnik.newyear.santa.roll.SantaRollManager;
import dev.jhonnik.newyear.santa.visual.SantaVisualData;
import dev.jhonnik.newyear.santa.visual.SantaVisualManager;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.upgrade.ToolUpgradeMenuManager;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.machine.ToyMachineMenuManager;
import dev.jhonnik.newyear.toy.machine.ToyMachineVisualData;
import dev.jhonnik.newyear.toy.machine.ToyMachineVisualManager;
import dev.jhonnik.newyear.tree.TreeAttackInput;
import dev.jhonnik.newyear.snow.SnowHoverHud;
import dev.jhonnik.newyear.tree.TreeProgressHud;
import dev.jhonnik.newyear.tree.Wood;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonData;
import dev.jhonnik.newyear.wrappingpaper.button.WrappingPaperCraftButtonManager;
import dev.jhonnik.newyear.wrappingpaper.menu.WrappingPaperCraftMenuManager;
import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.aura.Aura;
import dev.matswuuu.simulator.aura.AuraDefinition;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuManager;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.Pet;
import dev.matswuuu.simulator.pet.PetDefinition;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.pet.PetService;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.StaticValueElement;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.TutorialService;
import dev.matswuuu.simulator.tutorial.handler.UITutorialHintHandler;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.WorldTeleportMenuManager;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.render.context.type.Overlay;

public final class NewYearSimulatorMod extends SimulatorMod {

    private DayNightHud dayNightHud;

    @Override
    protected void registerBinds() {
        super.registerBinds();
        KeyBind.of(
                NewYearI18n.KEYBIND_EVENT_REGISTER,
                Keyboard.KEY_X,
                () -> getBean(AbuseInviteHud.class).register()
        );
    }

    @Override
    public String getBindCategory() {
        return "New Year Simulator";
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        registerBean(new RecyclerPlateHintHandler(getBean(TutorialService.class)));

        getBean(GlossaryMenuManager.class).getMenu().registerPage(Toy.TYPE, ToyGlossaryPage::new);
        getBean(WorldTeleportMenuManager.class).getMenu().setWorldColumns(1);

        registerBean(new NewYearMenuTheme());

        registerBean(new AbuseInviteHud(
                NewYearI18n.KEYBIND_EVENT_REGISTER,
                NewYearI18n.ABUSE_INVITE_REGISTER,
                NewYearI18n.ABUSE_INVITE_UNREGISTER
        ));
        registerBean(new AbuseRollHud(
                NewYearI18n.ABUSE_ROLL_HEADER,
                NewYearI18n.ABUSE_ROLL_HEADER_ANONYMOUS,
                NewYearI18n.ABUSE_ROLL_SPLASH,
                getBean(HudService.class).getTopHud()
        ));

        registerBean(new PetService());

        VisualObjectService visualObjectService = getBean(VisualObjectService.class);

        TopHudVisibility visibility = new TopHudVisibility(getBean(HudService.class).getTopHud());

        dayNightHud = registerBean(new DayNightHud());
        registerBean(new SnowfallRenderer());

        GameObject.REGISTRY.registerSubtype(Pet.TYPE, Pet.class);
        GameObject.REGISTRY.registerSubtype(Aura.TYPE, Aura.class);
        GameObjectDefinition.REGISTRY.registerSubtype(Pet.TYPE, PetDefinition.class);
        GameObjectDefinition.REGISTRY.registerSubtype(Aura.TYPE, AuraDefinition.class);

        GameObject.REGISTRY.registerSubtype(Artifact.TYPE, Artifact.class);
        GameObject.REGISTRY.registerSubtype(Flower.TYPE, Flower.class);
        GameObject.REGISTRY.registerSubtype(Wood.TYPE, Wood.class);
        GameObject.REGISTRY.registerSubtype(Gift.TYPE, Gift.class);
        GameObject.REGISTRY.registerSubtype(Tool.TYPE, Tool.class);
        GameObject.REGISTRY.registerSubtype(Paint.TYPE, Paint.class);
        GameObject.REGISTRY.registerSubtype(AbuseRouletteItem.TYPE, AbuseRouletteItem.class);
        GameObject.REGISTRY.registerSubtype(Paper.TYPE, Paper.class);
        GameObject.REGISTRY.registerSubtype(WrappingPaper.TYPE, WrappingPaper.class);
        GameObject.REGISTRY.registerSubtype(Toy.TYPE, Toy.class);

        RecyclerBarManager recyclerBarManager = registerBean(new RecyclerBarManager());
        AbuseBannerManager abuseBannerManager = registerBean(new AbuseBannerManager());
        visualObjectService.registerVisualType(AbuseBannerData.TYPE, AbuseBannerData.class);
        visualObjectService.registerManager(abuseBannerManager);

        visualObjectService.registerVisualType(RecyclerBarData.TYPE, RecyclerBarData.class);
        visualObjectService.registerManager(recyclerBarManager);

        registerBean(new ToolUpgradeMenuManager());
        registerBean(new WrappingPaperCraftMenuManager());
        registerBean(new GiftCraftMenuManager());
        registerBean(new ElfMenuManager());
        registerBean(new GiftUpgradeMenuManager());
        registerBean(new FortuneWheelManager());
        registerBean(new PatronManager());
        registerBean(new CatManager(getBean(HudService.class).getMainHud()));
        registerBean(new ResourcePickupHud());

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
        registerBean(new SnowHoverHud(visibility));

        FlowerVisualManager flowerVisualManager = registerBean(new FlowerVisualManager(visibility));
        visualObjectService.registerVisualType(FlowerVisualData.TYPE, FlowerVisualData.class);
        visualObjectService.registerManager(flowerVisualManager);
        registerBean(new FlowerBloomVisual(flowerVisualManager));

        registerBean(new ToyMachineMenuManager());
        ToyMachineVisualManager toyMachineVisualManager = registerBean(new ToyMachineVisualManager(visibility));
        visualObjectService.registerVisualType(ToyMachineVisualData.TYPE, ToyMachineVisualData.class);
        visualObjectService.registerManager(toyMachineVisualManager);

        SantaRollManager santaRollManager = registerBean(new SantaRollManager(getBean(NewYearMenuTheme.class)));
        SantaBagMenuManager santaBagMenuManager = registerBean(new SantaBagMenuManager());
        SantaVisualManager santaVisualManager = registerBean(
                new SantaVisualManager(santaBagMenuManager, visibility, santaRollManager)
        );

        visualObjectService.registerVisualType(SantaVisualData.TYPE, SantaVisualData.class);
        visualObjectService.registerManager(santaVisualManager);

        registerBean(new GiftReservations());
        SleighManager sleighManager = registerBean(new SleighManager(visibility, getBean(NewYearMenuTheme.class)));
        visualObjectService.registerVisualType(SleighStationData.TYPE, SleighStationData.class);
        visualObjectService.registerManager(sleighManager.getStationVisualManager());
    }

    @Override
    public void init() {
        super.init();

        NewYearTooltips.init();

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();

        inventoryMenu.addPage(new GiftPage(inventoryMenu, getBean(GiftReservations.class)));
        inventoryMenu.addPage(new ToyPage(inventoryMenu));
        inventoryMenu.addPage(new ArtifactPage(inventoryMenu));
        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new NewYearOtherItemsPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));
        inventoryMenu.addPage(new NewYearSettingsPage(inventoryMenu));

        getBean(FortuneWheelManager.class).attach();
        getBean(CatManager.class).attach();

        NewYearTooltips.apply(
                inventoryMenu.getRootElement(),
                NewYearTooltips.Style.CHRISTMAS_2
        );

        HudService hudService = getBean(HudService.class);
        StaticValueElement<?> moneyElement = new StaticValueElement<>(NewYearResource.MONEY, "\uE108", NewYearI18n.COMMON_MONEY);

        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, SimulatorTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, SimulatorTexture.INVENTORY_BIND)
                .addValueElement(0, NewYearTooltips.text(
                        new StaticValueElement<>("rebirth", "\uE0CE", NewYearI18n.COMMON_REBIRTHS),
                        NewYearI18n.COMMON_REBIRTHS,
                        true
                ))
                .addValueElement(0, NewYearTooltips.text(
                        new StaticValueElement<>(NewYearResource.SNOWFLAKES, "\uE3C5", NewYearI18n.COMMON_SNOWFLAKES),
                        NewYearI18n.COMMON_SNOWFLAKES,
                        true
                ))
                .addValueElement(1, NewYearTooltips.text(
                        moneyElement,
                        NewYearI18n.COMMON_MONEY,
                        true
                ));

        getBean(ResourcePickupHud.class).attach(mainHud);

        UIHintElement moneyHint = new UIHintElement("money")
                .setText(NewYearI18n.COMMON_FIRST_TOY_MONEY)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(moneyElement.asElement());
        TutorialSequence hudTutorial = new TutorialSequence("nye.main-hud");
        hudTutorial.addHint(moneyHint);
        mainHud.addTutorialSequence(hudTutorial);
        getBean(TutorialService.class).registerHintHandler("main-hud", new UITutorialHintHandler(hudService::getMainHud));
        Enginex.getMinecraft().execute(() -> Overlay.add(moneyHint));

        TopHud topHud = hudService.getTopHud()
                .addValueElements(
                        NewYearTooltips.text(
                                new StaticValueElement<>(
                                        "playtime",
                                        "\uE0C3",
                                        NewYearI18n.COMMON_PLAYTIME,
                                        true
                                ),
                                NewYearI18n.COMMON_PLAYTIME,
                                true
                        ),
                        NewYearTooltips.text(
                                new StaticValueElement<>(
                                        "top",
                                        "",
                                        NewYearI18n.COMMON_TOP_PLACE,
                                        true
                                ),
                                NewYearI18n.COMMON_TOP_PLACE,
                                true
                        ),
                        dayNightHud.getElement()
                );

        hudService.registerHudUpdater(
                NewYearResource.MONEY,
                BigNumber.class,
                value -> mainHud.updateText(
                        NewYearResource.MONEY,
                        value,
                        ValueElement.NUMBER,
                        ValueElement.NUMBER_DIFF
                )
        );

        hudService.registerHudUpdater(
                "playtime",
                String.class,
                value -> topHud.updateText(
                        "playtime",
                        Enginex.getClientApi().languageManager().getCurrentLocale().formatMessage(value)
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
                NewYearResource.SNOWFLAKES,
                BigNumber.class,
                value -> mainHud.updateText(NewYearResource.SNOWFLAKES, value.getFormatted())
        );

        hudService.registerHudUpdater(
                "top",
                String.class,
                value -> topHud.updateText("top", value)
        );

        NewYearTooltips.apply(
                mainHud,
                NewYearTooltips.Style.CHRISTMAS_2
        );

        NewYearTooltips.apply(
                topHud,
                NewYearTooltips.Style.CHRISTMAS_2
        );

        getBean(SantaRollManager.class).attach(topHud);
    }
}
