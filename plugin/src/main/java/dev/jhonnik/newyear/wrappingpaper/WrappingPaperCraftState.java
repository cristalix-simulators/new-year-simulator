package dev.jhonnik.newyear.wrappingpaper;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class WrappingPaperCraftState {

    private List<WrappingPaperCraftOrder> orders = new ArrayList<>();

    private long activeStartedAt;
    private long activeFinishesAt;

    private Map<String, BigNumber> readyOutputs = new LinkedHashMap<>();

    public static int outputLevel(String key) {
        int separator = key.lastIndexOf(':');
        return separator < 0 ? 1 : Integer.parseInt(key.substring(separator + 1));
    }
}
