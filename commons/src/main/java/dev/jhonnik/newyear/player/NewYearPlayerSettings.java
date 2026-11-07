package dev.jhonnik.newyear.player;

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

    @Getter(AccessLevel.NONE)
    @SerializedName("showOtherGiftThrows")
    private Boolean showOtherGiftThrows;

    public boolean hasShowOtherGiftThrows() {
        return showOtherGiftThrows != null;
    }

    public boolean isShowOtherGiftThrows() {
        return !Boolean.FALSE.equals(showOtherGiftThrows);
    }
}
