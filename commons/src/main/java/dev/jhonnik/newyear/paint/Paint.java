package dev.jhonnik.newyear.paint;

import dev.jhonnik.newyear.resource.LevelledRarityResource;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class Paint extends LevelledRarityResource {

    public static final String TYPE = "paint";

    @Override
    public int getOrder() {
        return 2;
    }

}
