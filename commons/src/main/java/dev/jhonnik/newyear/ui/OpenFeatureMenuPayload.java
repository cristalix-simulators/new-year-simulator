package dev.jhonnik.newyear.ui;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenFeatureMenuPayload {
    public static final String CHANNEL = "nye:feature-menu";
    @SerializedName("menu")
    private String menu;
}
