package dev.jhonnik.newyear;

import lombok.experimental.UtilityClass;

@UtilityClass
public class NewYearSound {

    private final String BASE_URL = "https://rustorage.c7x.dev/matswuuu/simulators/dev/new-year/sounds/nye/";

    public final String UPGRADER_TICK = BASE_URL + "upgrader_tick.ogg";
    public final String UPGRADER_SUCCESS = BASE_URL + "upgrader_success.ogg";
    public final String UPGRADER_FAILURE = BASE_URL + "upgrader_failure.ogg";
    public final String UI_CLICK = BASE_URL + "interface_button_click.ogg";
    public final String NPC_CLICK = BASE_URL + "npc_click.ogg";
    public final String SANTA_GIFT_FALL = BASE_URL + "santa_gift_fall.ogg";
    public final String SANTA_FLIGHT = BASE_URL + "santa_flight.ogg";
    public final String GIFT_ROLL_REWARD = BASE_URL + "gift_roll_reward.ogg";
    public final String GIFT_ROLL_SPIN = BASE_URL + "gift_roll_spin.ogg";
    public final String GIFT_CONFETTI_BURST = BASE_URL + "gift_confetti_burst.ogg";
    public final String SUCCESS = BASE_URL + "success.ogg";
    public final String PAPER = BASE_URL + "paper.ogg";
    public final String WOOD_HIT = BASE_URL + "wood_hit.ogg";
    public final String GIFT_DELIVERY_SUCCESS = BASE_URL + "gift_delivery_success.ogg";
    public final String DAY_START = BASE_URL + "day_start.ogg";
    public final String NIGHT_START = BASE_URL + "night_start.ogg";
    public final String GIFT_RIBBON_TIE = BASE_URL + "gift_ribbon_tie.ogg";
    public final String BAG_FILL = BASE_URL + "bag_fill.ogg";
    public final String EVENT_JOIN = BASE_URL + "event_join.ogg";
    public final String EVENT_LEAVE = BASE_URL + "event_leave.ogg";
    public final String EVENT_END = BASE_URL + "event_end.ogg";
    public final String EVENT_PLAYER_ELIMINATED = BASE_URL + "event_player_eliminated.ogg";
    public final String EVENT_PLAYER_KILLED = BASE_URL + "event_player_killed.ogg";
    public final String SNOWBALL_HIT = BASE_URL + "snowball_hit.ogg";
    public final String ZONE_SHRINK = BASE_URL + "zone_shrink.ogg";
    public final String RACE_RING_PASS = BASE_URL + "race_ring_pass.ogg";
    /**
     * 100 ms long, played every tick of a boost.
     */
    public final String RACE_NITRO = BASE_URL + "race_nitro.ogg";
    public final String GIFT_DROP_SUCCESS = BASE_URL + "gift_drop_success.ogg";
    public final String GIFT_DROP_FAIL = BASE_URL + "gift_drop_fail.ogg";
    public final String ARTIFACT_OBTAIN = BASE_URL + "artifact_obtain.ogg";

    /**
     * @param file the name of a file of the sounds, for the sounds named by the configs
     */
    public String url(String file) {
        return BASE_URL + file;
    }
}
