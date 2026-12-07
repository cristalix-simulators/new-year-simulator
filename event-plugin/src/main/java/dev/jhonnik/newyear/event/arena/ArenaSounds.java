package dev.jhonnik.newyear.event.arena;

import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.soundplayer.data.Sound;
import gg.cristalix.wada.component.soundplayer.data.SoundAttenuationType;
import gg.cristalix.wada.component.soundplayer.data.SoundCategory;
import lombok.experimental.UtilityClass;
import org.bukkit.entity.Player;

/**
 * Sounds of the arenas that are heard the same wherever the player is.
 */
@UtilityClass
public class ArenaSounds {

    public void play(Player player, String url, float volume, float pitch) {
        Wada.get().getSoundPlayer().play(Sound.builder()
                .url(url)
                .location(player.getLocation())
                .attenuation(SoundAttenuationType.NONE)
                .volume(volume)
                .pitch(pitch)
                .skipIfAlreadyPlaying(false)
                .category(SoundCategory.MASTER)
                .build(), player);
    }

}
