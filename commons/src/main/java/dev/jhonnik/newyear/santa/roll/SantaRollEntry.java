package dev.jhonnik.newyear.santa.roll;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SantaRollEntry {

    @SerializedName("id")
    private String id;
    @SerializedName("weight")
    private int weight;

    @SerializedName("parts")
    private List<Part> parts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Part {

        @SerializedName("name")
        private String name;
        @SerializedName("quantity")
        private String quantity;
        @SerializedName("display")
        private Display display;
    }
}
