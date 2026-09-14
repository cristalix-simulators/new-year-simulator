package dev.jhonnik.newyear.tool.upgrade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BuyToolUpgradePayload {

    private String toolName;
    private String upgradeId;
}