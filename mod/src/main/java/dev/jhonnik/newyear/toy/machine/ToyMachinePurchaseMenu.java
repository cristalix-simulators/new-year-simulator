package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class ToyMachinePurchaseMenu extends AbstractMenu {

    private final DonateModal donateModal;

    public ToyMachinePurchaseMenu() {
        donateModal = new DonateModal() {
            private final Text purchaseHint = new Text(NewYearI18n.TOY_TUTORIAL_PURCHASE)
                    .setAutoSkip(280)
                    .setOriginAndAlign(Relative.CENTER)
                    .setEnabled(false);

            {
                Button help = new Button("?")
                        .setSize(new V3(32, 32))
                        .setAlign(Relative.CENTER);
                help.registerEvent(ButtonLeftActionEvent.class,
                        event -> purchaseHint.setEnabled(!purchaseHint.isEnabled()));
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
