package dev.jhonnik.newyear.abuse;

/**
 * What the abuse service answers to an {@link AbuseRequestPayload}.
 */
public enum AbuseResponse {
    STARTED,
    STOPPED,
    /** An abuse is running or rolling. */
    BUSY,
    COOLDOWN,
    /** No such abuse, or none is configured. */
    UNKNOWN,
    DISABLED,
    NOT_RUNNING
}
