package dev.jhonnik.newyear.recycler;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

public final class RecyclerBar extends WorldVisualObject {

    private final RecyclerService service;
    private final GameObjectService objects;
    private final RecyclerService.Station station;
    private final int resourceLevel;
    private final String title;
    private final double[] size;

    public RecyclerBar(
            Location location,
            double[] size,
            String title,
            RecyclerService.Station station,
            int resourceLevel,
            RecyclerService service,
            GameObjectService objects
    ) {
        super(location);

        this.size = size.clone();
        this.title = title;
        this.station = station;
        this.resourceLevel = resourceLevel;
        this.service = service;
        this.objects = objects;
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        NewYearPlayer player = (NewYearPlayer) viewer;
        RecyclerState state = service.findState(player, station, resourceLevel);
        long now = System.currentTimeMillis();

        RecyclerBarData data = new RecyclerBarData();
        data.setId(getId());
        data.setStation(station.name());
        data.setTitle(title);
        data.setPos(MessageUtils.toArray(getLocation()));
        data.setRotation(new double[] {
                normalized(getLocation().getPitch()),
                normalized(getLocation().getYaw()),
                0
        });
        data.setSize(size.clone());
        data.setSnapshotAt(now);
        data.setRemainingMillis(service.remainingMillis(player, state, now));

        data.setReadyCount(BigNumber.ZERO);

        if (state == null) {
            return data;
        }

        for (RecyclerStock stock : state.getStocks()) {
            if (stock.getRemainingCount() == null || !stock.getRemainingCount().greaterThan(BigNumber.ZERO)) {
                continue;
            }

            data.getStocks().add(view(
                    stock.getInputName(),
                    stock.getInputLevel(),
                    stock.getRemainingCount()
            ));
        }

        RecyclerStock active = state.getActiveStock();

        if (active != null) {
            data.setCurrentInput(view(active.getInputName(), active.getInputLevel(), new BigNumber(1)));

            data.setCurrentOutput(view(active.getOutputName(), active.getOutputLevel(), new BigNumber(1)));

            data.setActiveStartedAt(state.getActiveStartedAt());
            data.setActiveFinishesAt(state.getActiveFinishesAt());
        }

        BigNumber readyCount = BigNumber.ZERO;
        for (BigNumber amount : state.getReadyOutputs().values()) {
            readyCount = readyCount.add(amount);
        }
        data.setReadyCount(readyCount);
        return data;
    }

    private RecyclerItemView view(String name, int level, BigNumber count) {
        GameObject object = objects.create(name);

        if (!(object instanceof NewYearResourceObject resource)) {
            throw new IllegalStateException(
                    "Recycler item is not a resource: " + name
            );
        }

        RecyclerItemView view = new RecyclerItemView();
        view.setName(name);
        view.setDisplayName(SimulatorI18n.of(NewYearI18n.COMMON_COLORED_NAME, resource.getDisplayNameColor(), resource.getDisplayName()));
        view.setDisplay(service.getItemDisplay(resource));
        view.setCount(count);
        view.setLevel(level);
        return view;
    }

    private double normalized(float angle) {
        double result = angle % 360;
        return result < 0 ? result + 360 : result;
    }
}
