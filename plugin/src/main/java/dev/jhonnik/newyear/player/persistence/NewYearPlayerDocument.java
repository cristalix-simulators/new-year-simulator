package dev.jhonnik.newyear.player.persistence;

import dev.jhonnik.newyear.flower.tool.FlowerTool;
import dev.jhonnik.newyear.flower.tool.persistent.FlowerToolDocument;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.SimulatorPlayerDocument;
import dev.matswuuu.simulator.settings.persistence.PlayerSettingsDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@EqualsAndHashCode(callSuper = true)
public class NewYearPlayerDocument extends SimulatorPlayerDocument<NewYearPlayer> {

    private List<FlowerToolDocument> flowerTools = new ArrayList<>();
    private String selectedFlowerToolName;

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

        setFlowerTools(player.getFlowerTools().values().stream()
                .map(tool -> GameObjectDocument.<FlowerTool, FlowerToolDocument>from(tool))
                .toList()
        );

        setSelectedFlowerToolName(player.getSelectedFlowerToolName());
    }

    @Override
    public NewYearPlayer read() {
        NewYearPlayer player = super.read();

        player.setFlowerTools(getFlowerTools().stream()
                .map(FlowerToolDocument::to)
                .collect(Collectors.toMap(FlowerTool::getName, tool -> tool))
        );

        player.setSelectedFlowerToolName(getSelectedFlowerToolName());

        return player;
    }
}
