package dev.jhonnik.newyear.santa.menu;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpenSantaBagRequest {

    public static final String CHANNEL = "nye:santa-bag-open";

    private UUID requestId;
    private String worldId;
}