package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.player.SimulatorPlayerSettings;
import lombok.Data;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class NewYearPlayerSettings extends SimulatorPlayerSettings {

    public static final String REFRESH_CHANNEL = NewYearChannel.CHANNEL_REF_SETTINGS;

    @Getter(AccessLevel.NONE)
    @SerializedName("showOtherGiftThrows")
    private Boolean showOtherGiftThrows;

    @Getter(AccessLevel.NONE)
    @SerializedName("fallingSnow")
    private Boolean fallingSnow;

    public boolean hasFallingSnow() {
        return fallingSnow != null;
    }

    public boolean isFallingSnow() {
        return !Boolean.FALSE.equals(fallingSnow);
    }

    public boolean hasShowOtherGiftThrows() {
        return showOtherGiftThrows != null;
    }

    public boolean isShowOtherGiftThrows() {
        return !Boolean.FALSE.equals(showOtherGiftThrows);
    }
}
