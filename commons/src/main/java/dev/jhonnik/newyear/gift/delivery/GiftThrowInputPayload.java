package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowInputPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_G_THROW_INPUT;

    @SerializedName("attemptId")
    private UUID attemptId;
    @SerializedName("action")
    private Action action;

    public enum Action {
        @SerializedName("START") START,
        @SerializedName("RELEASE") RELEASE,
        @SerializedName("CANCEL") CANCEL
    }
}
