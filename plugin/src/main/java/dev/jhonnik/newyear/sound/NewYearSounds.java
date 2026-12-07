package dev.jhonnik.newyear.sound;

import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundAttenuationType;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import lombok.experimental.UtilityClass;
import org.bukkit.entity.Player;

/**
 * Sounds of single players that are heard the same wherever the player is.
 */
@UtilityClass
public class NewYearSounds {

    public void play(Player player, String url) {
        Wada.get().getSoundPlayer().play(Sound.builder()
                .url(url)
                .location(player.getLocation())
                .attenuation(SoundAttenuationType.NONE)
                .volume(1.0f)
                .skipIfAlreadyPlaying(false)
                .category(SoundCategory.MASTER)
                .build(), player);
    }

}
