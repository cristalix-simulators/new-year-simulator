package dev.jhonnik.newyear.chat.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public final class ChatConfig {

    private boolean autoModeration = true;

    @NotBlank
    private String globalDisplayName;

    @NotBlank
    private String globalShortName;

    @Valid
    @NotNull
    private ChatChannelConfig local;
}
