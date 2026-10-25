package dev.jhonnik.newyear.tree;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TreeFocusPayload {

    public static final String CHANNEL = "sim:tree-focus";

    private boolean visible;
    private String displayName;
    private int durability;
    private int maxDurability;
    private long remainingCooldownMillis;
    private long totalCooldownMillis;

    public static TreeFocusPayload hidden() {
        return new TreeFocusPayload(
                false,
                null,
                0,
                0,
                0,
                0
        );
    }
}
