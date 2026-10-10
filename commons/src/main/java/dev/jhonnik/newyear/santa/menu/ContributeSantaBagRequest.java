package dev.jhonnik.newyear.santa.menu;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContributeSantaBagRequest {

    public static final String CHANNEL = "nye:san-bag-contrib";

    private UUID requestId;
    private String worldId;
    private List<UUID> giftIds;
}