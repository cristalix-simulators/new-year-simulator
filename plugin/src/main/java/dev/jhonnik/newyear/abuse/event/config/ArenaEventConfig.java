package dev.jhonnik.newyear.abuse.event.config;

import dev.matswuuu.simulator.reward.config.Reward;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a game server does for an event that runs on the arena realm: the registration, the winners and the rewards.
 * The game itself is configured on the arena realm.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ArenaEventConfig {

    private boolean enabled = false;

    /**
     * The arena abuse that opens the registration names this id as its {@code eventId}.
     */
    @NotBlank
    private String eventId;

    /**
     * Nobody can register on a server when this many players are on its list, and one arena takes this many at most.
     * 0 means no limit.
     */
    @PositiveOrZero
    private int maxPlayers = 0;

    /**
     * Rewards for taking part, when the event gives them.
     */
    private List<@Valid Reward> participationRewards = new ArrayList<>();

    /**
     * Rewards by place, 1 is the winner.
     */
    private Map<Integer, List<@Valid Reward>> rewards = new HashMap<>();

    /**
     * i18n keys. The winner message gets the full nickname.
     */
    private String closedMessage = "";
    private String unavailableMessage = "";
    private String notEnoughPlayersMessage = "";
    private String fullMessage = "";
    private String winnerMessage = "";

    /**
     * How long the winner stays on the screen.
     */
    @NotNull
    private Duration resultsDuration = Duration.ofSeconds(10);

}
