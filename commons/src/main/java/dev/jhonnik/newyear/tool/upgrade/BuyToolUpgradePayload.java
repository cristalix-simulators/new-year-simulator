package dev.jhonnik.newyear.tool.upgrade;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BuyToolUpgradePayload {

    private String toolName;
    private String upgradeId;
}