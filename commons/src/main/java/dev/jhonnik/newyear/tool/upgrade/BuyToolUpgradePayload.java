package dev.jhonnik.newyear.tool.upgrade;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BuyToolUpgradePayload {

    @SerializedName("toolName")
    private String toolName;
    @SerializedName("upgradeId")
    private String upgradeId;
}