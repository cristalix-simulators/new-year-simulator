package dev.jhonnik.newyear;

import dev.matswuuu.simulator.SimulatorMod;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.aura.AuraPage;
import dev.matswuuu.simulator.element.HudService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.pet.PetPage;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.InventoryMenuManager;
import dev.matswuuu.simulator.player.hud.MainHud;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.player.notification.NotificationHistoryPage;

public final class NewYearSimulatorMod extends SimulatorMod {

    @Override
    public String getBindCategory() {
        return "New Year Simulator";
    }

    @Override
    public void init() {
        super.init();

        InventoryMenu inventoryMenu = getBean(InventoryMenuManager.class).getInventoryMenu();

        inventoryMenu.addPage(new PetPage(inventoryMenu));
        inventoryMenu.addPage(new AuraPage(inventoryMenu));
        inventoryMenu.addPage(new NotificationHistoryPage(inventoryMenu));

        HudService hudService = getBean(HudService.class);

        MainHud mainHud = hudService.getMainHud()
                .addBindElement(OPEN_WORLD_TELEPORT, SimulatorTexture.WORLD_BIND)
                .addBindElement(OPEN_INVENTORY, SimulatorTexture.INVENTORY_BIND)
                .addValueElement(0, new ValueElement<>("money", "\uE108", "Деньги"))
                .addValueElement(0,new ValueElement<>("rebirth","\uE0CE","Перерождения"));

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
    }
}