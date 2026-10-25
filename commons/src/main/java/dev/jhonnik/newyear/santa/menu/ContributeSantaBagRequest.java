package dev.jhonnik.newyear.santa.menu;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContributeSantaBagRequest {

    public static final String CHANNEL = "nye:san-bag-contrib";

    private UUID requestId;
    private String worldId;
    private List<UUID> giftIds;
}