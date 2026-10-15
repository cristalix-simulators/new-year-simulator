package dev.jhonnik.newyear.ui.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
public class MenuThemeConfig {

    @NotNull
    private Map<String, @Pattern(regexp = "^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$") String> colors = new LinkedHashMap<>();
}