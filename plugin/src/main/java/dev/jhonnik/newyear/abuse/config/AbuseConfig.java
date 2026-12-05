package dev.jhonnik.newyear.abuse.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Realm side of {@code simulator.abuse}: display, effects, permissions and donate product.
 * Timing rules (cooldown, durations, weights) belong to the abuse service.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AbuseConfig {

    private boolean enabled = false;

    /**
     * Donate product that grants a roulette item.
     */
    private String donateProductId = "abuse-roulette";
    private String itemTexture = "";

    private String startPermission = "simulator.abuse.start";
    private String stopPermission = "simulator.abuse.stop";

    /**
     * Owner line of the booster card shown while an abuse runs.
     */
    private String ownerName = "";

    /**
     * i18n keys, started/ended are formatted with the abuse display name.
     */
    private String startedMessage = "";
    private String endedMessage = "";

    private List<AbuseProperties> abuses = new ArrayList<>();

    public Optional<AbuseProperties> find(String id) {
        return abuses.stream().filter(abuse -> abuse.getId().equals(id)).findFirst();
    }

}
