package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;

public class ToyMachinePurchaseMenu extends AbstractMenu {

    private final DonateModal donateModal;

    public ToyMachinePurchaseMenu() {
        donateModal = new DonateModal() {
            @Override
            public void close() {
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
