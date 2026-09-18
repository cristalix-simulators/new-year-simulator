package dev.jhonnik.newyear.recycler;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
public class RecyclerState {

    private List<RecyclerStock> stocks = new ArrayList<>();

    private int activeIndex = -1;

    private long activeStartedAt;
    private long activeFinishesAt;

    // готовые предметы, которым пока не хватило места в инвентаре
    private Map<String, BigNumber> readyOutputs = new LinkedHashMap<>();

    @JsonIgnore
    public RecyclerStock getActiveStock() {
        if (activeIndex < 0 || activeIndex >= stocks.size()) {
            return null;
        }
        return stocks.get(activeIndex);
    }

    @JsonIgnore
    public BigNumber getRemainingCount() {
        BigNumber result = new BigNumber();
        for (RecyclerStock stock : stocks) {
            result.add(stock.getRemainingCount());
        }
        return result;
    }
}