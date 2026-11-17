package dev.jhonnik.newyear.elf.menu;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.elf.ElfManagementService;
import dev.jhonnik.newyear.elf.ElfOperationResult;
import dev.jhonnik.newyear.elf.ElfOperationStatus;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.PayloadListener;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

@Slf4j
public final class ElfMenuActionPayloadListener
        implements PayloadListener<ElfMenuActionPayload> {

    private final ElfManagementService managementService;
    private final ElfMenuUpdateService updateService;

    public ElfMenuActionPayloadListener(ElfManagementService managementService, ElfMenuUpdateService updateService) {
        this.managementService = managementService;
        this.updateService = updateService;
    }

    @Override
    public @NonNull String getChannel() {
        return ElfMenuActionPayload.CHANNEL;
    }

    @Override
    public void onMessage(@NonNull Player bukkitPlayer, @NonNull ElfMenuActionPayload payload) {
        NewYearPlayer player = bukkitPlayer.getBungeePlayer();

        if (player == null || payload.getAction() == null) {
            return;
        }

        if (payload.getAction() == ElfMenuAction.CLOSE) {
            updateService.close(player);
            return;
        }

        ElfOperationResult result;

        try {
            result = switch (payload.getAction()) {
                case PURCHASE_ELF -> {
                    requireTarget(payload);

                    yield managementService.purchaseElf(
                            player,
                            payload.getWorldId(),
                            payload.getSection(),
                            payload.getSlotIndex()
                    );
                }

                case PURCHASE_SLOT -> {
                    requireTarget(payload);

                    yield managementService.purchaseSlot(
                            player,
                            payload.getWorldId(),
                            payload.getSection(),
                            payload.getSlotIndex()
                    );
                }

                case UPGRADE -> {
                    requireTarget(payload);

                    yield managementService.upgradeElf(
                            player,
                            payload.getWorldId(),
                            payload.getSection(),
                            payload.getSlotIndex(),
                            payload.getUpgradeType()
                    );
                }

                case SET_GIFT_SETTINGS -> {
                    requireTarget(payload);
                    yield managementService.setGiftSettings(player, payload.getWorldId(), payload.getSection(),
                            payload.getSlotIndex(), payload.getGiftSettings());
                }

                case SET_PAUSED -> {
                    requireTarget(payload);

                    yield managementService.setPaused(
                            player,
                            payload.getWorldId(),
                            payload.getSection(),
                            payload.getSlotIndex(),
                            payload.isPaused()
                    );
                }

                case CLOSE -> throw new IllegalStateException(
                        "CLOSE was handled earlier"
                );
            };
        } catch (IllegalArgumentException exception) {
            log.warn(
                    "Invalid elf menu request. "
                            + "playerId={}, action={}",
                    player.getId(),
                    payload.getAction(),
                    exception
            );

            result = ElfOperationResult.of(
                    ElfOperationStatus.INVALID_REQUEST,
                    null
            );
        } catch (IllegalStateException exception) {
            log.error(
                    "Failed to handle elf operation. "
                            + "playerId={}, action={}, "
                            + "worldId={}, section={}, "
                            + "slotIndex={}",
                    player.getId(),
                    payload.getAction(),
                    payload.getWorldId(),
                    payload.getSection(),
                    payload.getSlotIndex(),
                    exception
            );

            result = ElfOperationResult.of(ElfOperationStatus.INVALID_REQUEST, null);
        }

        updateService.sendActionResult(
                player,
                result.successful(),
                messageFor(
                        result.status(),
                        payload
                )
        );
    }

    private String messageFor(
            ElfOperationStatus status,
            ElfMenuActionPayload payload
    ) {
        if (status
                == ElfOperationStatus.SUCCESS) {
            return switch (payload.getAction()) {
                case PURCHASE_ELF ->
                        NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_ELF_HIRED;
                case PURCHASE_SLOT ->
                        NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SLOT_OPENED;
                case UPGRADE ->
                        NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_UPGRADE_PURCHASED;
                case SET_GIFT_SETTINGS -> NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_PACKING_SETTINGS_SAVED;
                case SET_PAUSED ->
                        payload.isPaused()
                                ? NewYearI18n.ELF_ELF_MENU_STATE_PAUSED
                                : NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_WORK_RESUMED;
                case CLOSE ->
                        null;
            };
        }

        return switch (status) {
            case NOT_ENOUGH_CURRENCY ->
                    NewYearI18n.COMMON_NOT_ENOUGH_SNOWFLAKES;
            case PREVIOUS_SLOT_LOCKED ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_OPEN_PREVIOUS_FIRST;
            case SLOT_ALREADY_PURCHASED ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SLOT_ALREADY_OPEN;
            case SLOT_REQUIRES_DONATE ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_EXTRA_SLOT_REQUIRED;
            case SLOT_UNAVAILABLE ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SLOT_UNAVAILABLE;
            case ELF_ALREADY_PRESENT ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SLOT_OCCUPIED;
            case ELF_NOT_FOUND ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_ELF_NOT_FOUND;
            case UPGRADE_MAX_LEVEL ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_UPGRADE_MAXED;
            case LOCATION_UNAVAILABLE ->
                    NewYearI18n.ELF_ELF_MENU_LOCATION_UNAVAILABLE;
            case SECTION_UNAVAILABLE ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SECTION_UNAVAILABLE;
            case SLOT_NOT_FOUND ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_SLOT_NOT_FOUND;
            case INVALID_REQUEST ->
                    NewYearI18n.ELF_ELF_MENU_ACTION_PAYLOAD_LISTENER_ACTION_UNAVAILABLE;
            case SUCCESS ->
                    throw new IllegalStateException(
                            "SUCCESS handled earlier"
                    );
        };
    }

    private void requireTarget(ElfMenuActionPayload payload) {
        if (payload.getWorldId() == null || payload.getWorldId().isBlank()) {
            throw new IllegalArgumentException("Elf worldId is missing");
        }

        if (payload.getSection() == null) {
            throw new IllegalArgumentException("Elf section is missing");
        }

        if (payload.getSlotIndex() < 0) {
            throw new IllegalArgumentException("Elf slot index is negative");
        }
    }
}
