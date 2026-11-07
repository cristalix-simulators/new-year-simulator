package dev.jhonnik.newyear.wrappingpaper.button;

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
public class ClickWrappingPaperCraftButtonPayload {

    @SerializedName("buttonId")
    private UUID buttonId;
}