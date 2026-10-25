package dev.jhonnik.newyear.ui;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MenuThemePayload {

    public static final String CHANNEL = "nye:menu-theme";

    private Map<String, String> colors;
}