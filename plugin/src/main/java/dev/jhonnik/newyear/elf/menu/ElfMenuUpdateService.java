package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class ElfMenuUpdateService {

    private final ElfMenuViewService viewService;
    private final MessageService messageService;

    /**
     * The last state sent to each open menu, without the one time flags. The payloads compare by value.
     */
    private final Map<UUID, ElfMenuPayload> viewers = new HashMap<>();

    public ElfMenuUpdateService(ElfMenuViewService viewService, MessageService messageService) {
        this.viewService = viewService;
        this.messageService = messageService;
    }

    public void open(NewYearPlayer player) {
        send(player, true, true, null);
    }

    public void open(NewYearPlayer player, String worldId, ElfSection section, int slotIndex) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        ElfMenuPayload state = createState(player);
        viewers.put(player.getId(), state);

        ElfMenuPayload payload = copy(state);
        payload.setOpenMenu(true);
        payload.setSelectedWorldId(worldId);
        payload.setSelectedSection(section);
        payload.setSelectedSlotIndex(slotIndex);

        messageService.send(bukkitPlayer, ElfMenuPayload.CHANNEL, payload);
    }

    public void close(NewYearPlayer player) {
        viewers.remove(player.getId());
    }

    public void sendActionResult(NewYearPlayer player, boolean successful, String message) {
        if (!viewers.containsKey(player.getId())) {
            return;
        }

        send(player, false, successful, message);
    }

    public void tick() {
        Iterator<Map.Entry<UUID, ElfMenuPayload>> iterator = viewers.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, ElfMenuPayload> entry = iterator.next();

            Player bukkitPlayer = Bukkit.getPlayer(entry.getKey());
            NewYearPlayer player = bukkitPlayer == null ? null : bukkitPlayer.getBungeePlayer();

            if (player == null) {
                iterator.remove();
                continue;
            }

            ElfMenuPayload state = createState(player);

            if (state.equals(entry.getValue())) {
                continue;
            }

            entry.setValue(state);
            messageService.send(bukkitPlayer, ElfMenuPayload.CHANNEL, state);
        }
    }

    private void send(NewYearPlayer player, boolean openMenu, boolean successful, String message) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            close(player);
            return;
        }

        ElfMenuPayload state = createState(player);
        viewers.put(player.getId(), state);

        ElfMenuPayload payload = copy(state);
        payload.setOpenMenu(openMenu);
        payload.setActionSuccessful(successful);
        payload.setMessage(message);

        messageService.send(bukkitPlayer, ElfMenuPayload.CHANNEL, payload);
    }

    private ElfMenuPayload createState(NewYearPlayer player) {
        return viewService.create(player, false, true, null);
    }

    /**
     * A shallow copy for the one time flags, so the stored state stays neutral. The lists are shared, nothing
     * changes them after the view is built.
     */
    private static ElfMenuPayload copy(ElfMenuPayload state) {
        ElfMenuPayload copy = new ElfMenuPayload();
        copy.setOpenMenu(state.isOpenMenu());
        copy.setActionSuccessful(state.isActionSuccessful());
        copy.setMessage(state.getMessage());
        copy.setBackgroundPath(state.getBackgroundPath());
        copy.setCurrencyResourceName(state.getCurrencyResourceName());
        copy.setCurrencyBalance(state.getCurrencyBalance());
        copy.setEnergy(state.getEnergy());
        copy.setMaximumEnergy(state.getMaximumEnergy());
        copy.setRegenerationPerMinute(state.getRegenerationPerMinute());
        copy.setEnergyLocked(state.isEnergyLocked());
        copy.setRestartThreshold(state.getRestartThreshold());
        copy.setLocations(state.getLocations());
        copy.setDonateProducts(state.getDonateProducts());
        copy.setSelectedWorldId(state.getSelectedWorldId());
        copy.setSelectedSection(state.getSelectedSection());
        copy.setSelectedSlotIndex(state.getSelectedSlotIndex());
        return copy;
    }
}
