package dev.jhonnik.newyear.friend.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.HashSet;
import java.util.Set;

@Data
public final class FriendBoostConfig {

    private boolean enabled = true;

    @NotNull
    private Set<@NotBlank String> realmTypes = new HashSet<>();

    @NotNull
    private Set<Integer> excludedRealmIds = new HashSet<>();

    private boolean excludeLobbyRealms = true;

    @DecimalMin("0")
    private double bonusPerFriend = 0.05;

    @Min(0)
    private int maxFriends = 10;

    @NotNull
    private Set<@NotBlank String> stats = new HashSet<>();

    @Min(1)
    @Max(3600)
    private int refreshSeconds = 15;

    @Min(1)
    @Max(3600)
    private int requestTimeoutSeconds = 8;

    @Min(1)
    @Max(86400)
    private int staleAfterSeconds = 30;

    @Min(1)
    @Max(86400)
    private int friendsCacheSeconds = 60;

    @Min(1)
    @Max(1000)
    private int pageSize = 100;

    @Min(1)
    @Max(10000)
    private int maxPages = 100;

    @Valid
    @NotNull
    private Display display = new Display();

    @AssertTrue(message = "Invalid friend boost timing or multiplier")
    public boolean isSettingsValid() {
        return Double.isFinite(bonusPerFriend)
                && Double.isFinite(1.0 + bonusPerFriend * maxFriends)
                && requestTimeoutSeconds < refreshSeconds
                && staleAfterSeconds > refreshSeconds + requestTimeoutSeconds;
    }

    @Data
    public static final class Display {

        private boolean enabled = true;

        @NotBlank
        private String title = "×{multiplier}";

        @NotBlank
        private String ownerName = "Друзья";

        @NotNull
        private String description =
                "Друзей на режиме: {friends}\n"
                        + "Учитывается для бонуса: {countedFriends}/{maxFriends}\n"
                        + "Доход и снежинки: +{bonusPercent}%";

        @NotBlank
        private String color = "GREEN";

        @NotNull
        private String texture = "";
    }
}