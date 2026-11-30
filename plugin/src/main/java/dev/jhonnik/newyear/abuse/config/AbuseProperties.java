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
     * Stat name to multiplier, e.g. {@code income-bonus: 3.0}.
     */
    private Map<String, Double> modifiers = new HashMap<>();

}
