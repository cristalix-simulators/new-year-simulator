package dev.jhonnik.newyear.wrappingpaper;

import dev.jhonnik.newyear.resource.LevelledRarityResource;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class WrappingPaper extends LevelledRarityResource {

    public static final String TYPE = "wrapping-paper";

    @Override
    public int getOrder() {
        return 3;
    }

}
