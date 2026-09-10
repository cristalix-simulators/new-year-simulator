package dev.jhonnik.newyear.chat.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public final class ChatChannelConfig {

    @NotBlank
    private String tag;

    @NotBlank
    private String displayName;

    @NotBlank
    private String shortName;

    private int priority;
}
