package dev.jhonnik.newyear.sound;

import dev.jhonnik.newyear.NewYearChannel;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.sound.SoundPlayer;

public final class NewYearSounds implements Bean {

    private static String baseUrl;
    private boolean active;

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(String.class, NewYearChannel.SOUND_SETTINGS, url ->
                Enginex.getMinecraft().execute(() -> {
                    if (active && url != null && (url.startsWith("https://") || url.startsWith("http://"))) {
                        baseUrl = url.endsWith("/") ? url : url + "/";
                    }
                })
        );
    }

    public static void play(String name, float volume) {
        play(name, volume, 1.0f);
    }

    public static void play(String name, float volume, float pitch) {
        if (baseUrl != null && Enginex.getMinecraft().getPlayer() != null) {
            SoundPlayer.play(baseUrl + name + ".ogg", volume * 0.5f, pitch);
        }
    }

    @Override
    public void destroy() {
        active = false;
        baseUrl = null;
    }
}
