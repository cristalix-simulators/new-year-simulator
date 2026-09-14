package dev.jhonnik.newyear.tool.upgrade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeView {

    private String id;

    private String displayName;
    private String description;

    private int currentLevel;
    private int nextLevel;

    /**
     * Cписок стоимости и дополнительных требований
     */
    private List<ToolUpgradeConditionView> conditions;

    private String currentValue;
    private String nextValue;

    private boolean maximumLevel;
    /**
     * true, когда все conditions выполнены
     * и существует следующий уровень.
     */
    private boolean purchasable;
}
