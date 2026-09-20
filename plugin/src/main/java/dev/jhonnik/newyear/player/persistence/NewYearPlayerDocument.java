package dev.jhonnik.newyear.player.persistence;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.jhonnik.newyear.recycler.RecyclerState;
import dev.jhonnik.newyear.tool.Tool;
import dev.jhonnik.newyear.tool.persistent.ToolDocument;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.*;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class NewYearPlayerDocument extends SimulatorPlayerDocument<NewYearPlayer> {

    private List<ToolDocument> tools = new ArrayList<>();
    private Map<String, String> selectedToolNames = new HashMap<>();

    private RecyclerState flowerRecycler = new RecyclerState();
    private RecyclerState woodRecycler = new RecyclerState();

    private Map<String, Long> toyMachineCooldownEndsAt = new HashMap<>();

    @Override
    protected NewYearPlayer createPlayer(UUID playerId) {
        return new NewYearPlayer(playerId);
    }

    @Override
    protected PlayerSettingsDocument<NewYearPlayerSettings> createSettings() {
        return new PlayerSettingsDocument<>();
    }

    @Override
    public void write(NewYearPlayer player) {
        super.write(player);

        setTools(player.getTools().values().stream()
                .map(tool -> GameObjectDocument.<Tool, ToolDocument>from(tool))
                .toList()
        );

        setSelectedToolNames(new HashMap<>(player.getSelectedToolNames()));

        setFlowerRecycler(player.getFlowerRecycler());
        setWoodRecycler(player.getWoodRecycler());

        setToyMachineCooldownEndsAt(new HashMap<>(player.getToyMachineCooldownEndsAt()));
    }

    @Override
    public NewYearPlayer read() {
        NewYearPlayer player = super.read();

        player.setTools(getTools().stream()
                .map(ToolDocument::to)
                .collect(Collectors.toMap(Tool::getName, tool -> tool))
        );

        player.setSelectedToolNames(
                selectedToolNames == null
                        ? new HashMap<>()
                        : new HashMap<>(selectedToolNames)
        );

        player.setFlowerRecycler(flowerRecycler == null ? new RecyclerState() : flowerRecycler);
        player.setWoodRecycler(woodRecycler == null ? new RecyclerState() : woodRecycler);

        player.setToyMachineCooldownEndsAt(
                toyMachineCooldownEndsAt == null
                        ? new HashMap<>()
                        : new HashMap<>(toyMachineCooldownEndsAt)
        );

        return player;
    }
}
