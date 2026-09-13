package dev.jhonnik.newyear.gift.config.persistent;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.game.BigNumberDocument;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class GiftDocument extends IdentifiableGameObjectDocument<Gift> {

    private BigNumberDocument price;
    private double priceBonus;

    @Override
    protected Gift read() {
        return new Gift();
    }

    @Override
    protected void write(Gift gift) {
        super.write(gift);

        setPrice(BigNumberDocument.from(gift.getPrice()));
        setPriceBonus(gift.getPriceBonus());
    }

    @Override
    protected void bind(Gift gift) {
        gift.setId(getId());
        gift.setName(getName());
        gift.setPrice(BigNumberDocument.to(getPrice()));
        gift.setPriceBonus(getPriceBonus());
    }
}
