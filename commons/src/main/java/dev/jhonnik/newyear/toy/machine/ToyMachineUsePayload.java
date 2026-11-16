package dev.jhonnik.newyear.toy.machine;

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
public class ToyMachineUsePayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_TOY_MACHINE_USE;

    @SerializedName("machineId")
    private UUID machineId;
}
