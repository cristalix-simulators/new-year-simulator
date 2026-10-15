package dev.jhonnik.newyear.santa.roll;

import dev.matswuuu.simulator.visual.display.Display;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SantaRollEntry {

    private String id;
    private int weight;

    private List<Part> parts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Part {

        private String name;
        private String quantity;
        private Display display;
    }
}
