package dev.jhonnik.newyear.ui;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenFeatureMenuPayload {
    public static final String CHANNEL = "nye:feature-menu";
    private String menu;
}
