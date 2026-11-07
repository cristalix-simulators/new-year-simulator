package dev.jhonnik.newyear.gift.craft.button;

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
public class ClickGiftCraftButtonPayload {

    @SerializedName("buttonId")
    private UUID buttonId;
}