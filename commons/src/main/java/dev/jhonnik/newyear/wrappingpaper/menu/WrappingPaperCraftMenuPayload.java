package dev.jhonnik.newyear.wrappingpaper.menu;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class WrappingPaperCraftMenuPayload {

    private int level;

    private long serverTimeMillis;
    private long activeStartedAt;
    private long activeFinishesAt;
    private long remainingMillis;

    private List<WrappingPaperCraftRecipeView> recipes;
    private List<WrappingPaperCraftOrderView> orders;
}