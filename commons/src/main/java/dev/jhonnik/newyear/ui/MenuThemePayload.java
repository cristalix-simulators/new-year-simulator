package dev.jhonnik.newyear.ui;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuThemePayload {

    public static final String CHANNEL = "nye:menu-theme";

    private Map<String, String> colors;
}