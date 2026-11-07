package dev.jhonnik.newyear.wrappingpaper.menu;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.NoArgsConstructor;

@EqualsAndHashCode
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WrappingPaperCraftOrderView {

    @SerializedName("result")
    private WrappingPaper result;
    @SerializedName("amount")
    private BigNumber amount;
    @SerializedName("unitDurationMillis")
    private long unitDurationMillis;
    @SerializedName("active")
    private boolean active;
}