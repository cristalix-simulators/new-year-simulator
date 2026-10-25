package dev.jhonnik.newyear.wrappingpaper.menu;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateWrappingPaperCraftPayload {

    private String resultName;
    private BigNumber amount;
}
