package dev.jhonnik.newyear.sound.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class NewYearSoundConfig {

    @NotBlank
    @Pattern(regexp = "https?://.+", message = "Sound base URL must be an HTTP(S) URL")
    private String baseUrl;
}
