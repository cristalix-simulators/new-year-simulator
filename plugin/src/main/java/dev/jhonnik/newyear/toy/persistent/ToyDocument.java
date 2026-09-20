package dev.jhonnik.newyear.toy.persistent;

import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.toy.ToyCondition;
import dev.matswuuu.simulator.game.persistent.IdentifiableGameObjectDocument;
import dev.matswuuu.simulator.rare.Rarity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ToyDocument extends IdentifiableGameObjectDocument<Toy> {

    private Rarity rarity;
    private ToyCondition condition;
    private double weight;

    @Override
    protected Toy read() {
        return new Toy();
    }

    @Override
    protected void write(Toy toy) {
        super.write(toy);

        setRarity(toy.getRarity());
        setCondition(toy.getCondition());
        setWeight(toy.getWeight());
    }

    @Override
    protected void bind(Toy toy) {
        toy.setId(getId());
        toy.setName(getName());
        toy.setRarity(getRarity());
        toy.setCondition(getCondition());
        toy.setWeight(getWeight());
    }
}
