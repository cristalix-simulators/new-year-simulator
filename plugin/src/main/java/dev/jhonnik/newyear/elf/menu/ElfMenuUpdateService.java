package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.elf.ElfSection;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.MessageService;
import org.bukkit.entity.Player;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class ElfMenuUpdateService {

    private final ElfMenuViewService viewService;
    private final MessageService messageService;
    private final ObjectMapper objectMapper;

    private final Map<UUID, NewYearPlayer> viewers = new HashMap<>();

    private final Map<UUID, String> lastStates = new HashMap<>();

    public ElfMenuUpdateService(
            ElfMenuViewService viewService,
            MessageService messageService,
            ObjectMapper objectMapper
    ) {
        this.viewService = viewService;
        this.messageService = messageService;
        this.objectMapper = objectMapper;
    }

    public void open(NewYearPlayer player) {
        viewers.put(player.getId(), player);
        lastStates.remove(player.getId());

        send(player, true, true, null);
    }

    public void open(NewYearPlayer player, String worldId, ElfSection section, int slotIndex) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            return;
        }

        viewers.put(player.getId(), player);

        ElfMenuPayload payload = createNeutralPayload(player);
        lastStates.put(player.getId(), serialize(payload));

        payload.setOpenMenu(true);
        payload.setSelectedWorldId(worldId);
        payload.setSelectedSection(section);
        payload.setSelectedSlotIndex(slotIndex);

        messageService.send(
                bukkitPlayer,
                ElfMenuPayload.CHANNEL,
                payload
        );
    }

    public void close(NewYearPlayer player) {
        viewers.remove(player.getId());
        lastStates.remove(player.getId());
    }

    public void sendActionResult(NewYearPlayer player, boolean successful, String message) {
        if (!viewers.containsKey(player.getId())) {
            return;
        }

        send(player, false, successful, message);
    }

    public void tick() {
        Iterator<Map.Entry<UUID, NewYearPlayer>> iterator = viewers.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, NewYearPlayer> entry = iterator.next();

            UUID playerId = entry.getKey();
            NewYearPlayer player = entry.getValue();

            Player bukkitPlayer = player.getPlayer();

            if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
                iterator.remove();
                lastStates.remove(playerId);
                continue;
            }

            ElfMenuPayload payload = createNeutralPayload(player);

            String state = serialize(payload);
            String previous = lastStates.get(playerId);

            if (state.equals(previous)) {
                continue;
            }

            lastStates.put(playerId, state);

            messageService.send(
                    bukkitPlayer,
                    ElfMenuPayload.CHANNEL,
                    payload
            );
        }
    }

    private void send(NewYearPlayer player, boolean openMenu, boolean successful, String message) {
        Player bukkitPlayer = player.getPlayer();

        if (bukkitPlayer == null || !bukkitPlayer.isOnline()) {
            close(player);
            return;
        }

        ElfMenuPayload neutral = createNeutralPayload(player);

        lastStates.put(player.getId(), serialize(neutral));

        neutral.setOpenMenu(openMenu);
        neutral.setActionSuccessful(successful);
        neutral.setMessage(message);

        messageService.send(
                bukkitPlayer,
                ElfMenuPayload.CHANNEL,
                neutral
        );
    }

    private ElfMenuPayload createNeutralPayload(NewYearPlayer player) {
        return viewService.create(
                player,
                false,
                true,
                null
        );
    }

    private String serialize(ElfMenuPayload payload) {
        return objectMapper.writeValueAsString(payload);
    }
}