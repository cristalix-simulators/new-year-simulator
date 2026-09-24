package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateWrappingPaperCraftPayload {

    private String resultName;
    private BigNumber amount;
}
