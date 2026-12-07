package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.abuse.config.AbuseConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.texture.TextureDisplay;

/**
 * Hands out roulette items: bought ones and the ones given back after a refused activation.
 */
public class AbuseRouletteItemService {

    private final ConfigSupplier<AbuseConfig> config;
    private final NewYearPlayerService playerService;

    public AbuseRouletteItemService(ConfigSupplier<AbuseConfig> config, NewYearPlayerService playerService) {
        this.config = config;
        this.playerService = playerService;
    }

    public void give(NewYearPlayer player, int quantity) {
        TextureDisplay display = new TextureDisplay();
        display.setPath(config.get().getItemTexture());

        AbuseRouletteItem item = new AbuseRouletteItem();
        item.setDisplay(display);
        item.setQuantity(new BigNumber(quantity));
        playerService.addItem(player, item);
    }

}
