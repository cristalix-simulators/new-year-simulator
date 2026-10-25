package dev.jhonnik.newyear.tree;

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
    private boolean attacking;
}
