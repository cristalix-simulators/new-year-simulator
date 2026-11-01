package dev.jhonnik.newyear.tree;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TreeWeakSpotPayload {
    public static final String CHANNEL = "sim:tree-weak-spot";
    private boolean visible;
    private double x;
    private double y;
    private double z;
    private int normalX;
    private int normalZ;
    private double halfSize;

    public static TreeWeakSpotPayload hidden() {
        return new TreeWeakSpotPayload(false, 0, 0, 0, 0, 0, 0);
    }
}
