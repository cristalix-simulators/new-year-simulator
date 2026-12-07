package dev.jhonnik.newyear.abuse.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AbuseProperties {

    private String id;

    /**
     * Event of an arena abuse. Players get an invite to register for it.
     */
    private String eventId;

    private String displayName;
    private String description;
    private String emoji = "";
    private String color = "ORANGE";
    private String texture = "";

    /**
     * Picture on top of the registration popup of an arena abuse, 512x256 (2:1). Empty means no picture.
     */
    private String banner = "";

    /**
     * Strip behind the title of this abuse while the roulette spins, 256x32. Empty means no picture.
     */
    private String rollBanner = "";
    /**
     * File of the sound played when the roulette stops on this abuse, empty for none.
     */
    private String rollSound = "";

    /**
     * Stat name to multiplier, e.g. {@code income-bonus: 3.0}.
     */
    private Map<String, Double> modifiers = new HashMap<>();

}
