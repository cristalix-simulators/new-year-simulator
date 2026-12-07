package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.NewYearChannel;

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

    public static final String CHANNEL = NewYearChannel.CHANNEL_TREE_ATTACK;
    public static final String HIT_FEEDBACK_CHANNEL = NewYearChannel.CHANNEL_TREE_HIT_FEEDBACK;
    /**
     * The body of a hit feedback message, only its arrival matters.
     */
    public static final String HIT_FEEDBACK = "hit";
    @SerializedName("attacking")
    private boolean attacking;
}
