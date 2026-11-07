package dev.jhonnik.newyear.tree;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TreeAttackPayload {

    public static final String CHANNEL = "sim:tree-attack";
    public static final String HIT_FEEDBACK_CHANNEL = "sim:tree-hit-feedback";
    @SerializedName("attacking")
    private boolean attacking;
}
