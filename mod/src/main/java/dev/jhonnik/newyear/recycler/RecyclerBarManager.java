package dev.jhonnik.newyear.recycler;

import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RecyclerBarManager implements VisualManager<RecyclerBarData, RecyclerBar> {

    private final Map<UUID, RecyclerBar> bars = new HashMap<>();

    @Override
    public String getType() {
        return RecyclerBarData.TYPE;
    }

    @Override
    public RecyclerBar getVisualObject(UUID id) {
        return bars.get(id);
    }

    @Override
    public void add(RecyclerBarData data) {
        RecyclerBar bar = new RecyclerBar();
        bar.applyData(data);
        bars.put(data.getId(), bar);
        WorldContext.add(bar);
    }

    @Override
    public void update(RecyclerBar bar, RecyclerBarData data) {
        bar.applyData(data);
    }

    @Override
    public void remove(RecyclerBar bar) {
        bars.remove(bar.getObjectId());
        WorldContext.remove(bar);
    }
}