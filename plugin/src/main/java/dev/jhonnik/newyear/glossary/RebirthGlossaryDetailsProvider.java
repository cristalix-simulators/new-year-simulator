package dev.jhonnik.newyear.glossary;

import dev.matswuuu.simulator.glossary.GlossaryDetailsProvider;
import dev.matswuuu.simulator.glossary.GlossaryObjectDetails;
import dev.matswuuu.simulator.rebirth.config.RebirthConfig;
import dev.matswuuu.simulator.rebirth.config.RebirthLevelProperties;
import dev.matswuuu.simulator.requirement.config.rebirth.RebirthRequirement;
import dev.matswuuu.simulator.reward.config.GameObjectReward;
import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

/**
 * Objects given by a rebirth belong to the last world that is open at that rebirth.
 */
public class RebirthGlossaryDetailsProvider implements GlossaryDetailsProvider {

    private final Map<String, GlossaryObjectDetails> details = new HashMap<>();

    public RebirthGlossaryDetailsProvider(RebirthConfig rebirthConfig, SimulatorWorldService worldService) {
        for (RebirthLevelProperties level : rebirthConfig.getLevels().values()) {
            String worldId = findWorld(worldService, level.getRebirth()).getId();
            for (Reward reward : level.getRewards()) {
                if (reward instanceof GameObjectReward) {
                    details.put(((GameObjectReward) reward).getName(),
                            GlossaryObjectDetails.builder().worldId(worldId).build());
                }
            }
        }
    }

    @Override
    public Map<String, GlossaryObjectDetails> getDetails() {
        return details;
    }

    private static SimulatorWorld findWorld(SimulatorWorldService worldService, int rebirth) {
        return worldService.getWorlds().stream()
                .filter(world -> world.getRequirements().stream()
                        .filter(RebirthRequirement.class::isInstance)
                        .allMatch(requirement -> ((RebirthRequirement) requirement).getValue().toInt() <= rebirth))
                .max(Comparator.comparingInt(SimulatorWorld::getIndex))
                .orElseThrow(() -> new IllegalStateException("No world is open at rebirth " + rebirth));
    }
}
