package dev.jhonnik.newyear.wrappingpaper.menu;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(exclude = {"serverTimeMillis", "remainingMillis"})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WrappingPaperCraftMenuPayload {

    @SerializedName("level")
    private int level;

    @SerializedName("serverTimeMillis")
    private long serverTimeMillis;
    @SerializedName("activeStartedAt")
    private long activeStartedAt;
    @SerializedName("activeFinishesAt")
    private long activeFinishesAt;
    @SerializedName("remainingMillis")
    private long remainingMillis;

    @SerializedName("recipes")
    private List<WrappingPaperCraftRecipeView> recipes;
    @SerializedName("orders")
    private List<WrappingPaperCraftOrderView> orders;
}