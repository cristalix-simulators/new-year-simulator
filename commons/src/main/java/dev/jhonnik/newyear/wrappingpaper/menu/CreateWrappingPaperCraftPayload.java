package dev.jhonnik.newyear.wrappingpaper.menu;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("resultName")
    private String resultName;
    @SerializedName("amount")
    private BigNumber amount;
}
