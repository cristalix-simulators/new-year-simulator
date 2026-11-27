package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToyMachinePurchaseMenu extends AbstractMenu {

    private final DonateModal donateModal;

    public ToyMachinePurchaseMenu() {
        donateModal = new DonateModal() {
            private final Text purchaseHint = new Text()
                    .setAutoSkip(290)
                    .setOriginAndAlign(Relative.CENTER)
                    .setEnabled(false);

            {
                Button help = new Button("?")
                        .setSize(new V3(38, 38))
                        .setTooltip(SimulatorI18n.TUTORIAL_INFO_TOOLTIP)
                        .setAlign(Relative.CENTER);
                help.registerEvent(ButtonLeftActionEvent.class, event -> {
                    purchaseHint.setValue(UIHintElement.formatText(NewYearI18n.TOY_TUTORIAL_PURCHASE, TUTORIAL_HINT));
                    purchaseHint.setEnabled(!purchaseHint.isEnabled());
                });
                root.addChild(help, purchaseHint);
            }

            @Override
            public void close() {
                purchaseHint.setEnabled(false);
                super.close();
                ToyMachinePurchaseMenu.this.close();
            }
        };

        donateModal.setOnEscapeClose(this::close);
        donateModal.setOnSuccessPurchase(this::close);

        addModal(donateModal);
    }

    public void openPurchase(String productId) {
        if (productId == null || productId.trim().isEmpty()) {
            return;
        }

        open();
        donateModal.load(productId, 1);
        donateModal.open();
    }
}
