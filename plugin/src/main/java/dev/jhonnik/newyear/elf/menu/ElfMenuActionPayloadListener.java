package dev.jhonnik.newyear.elf.menu;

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
                        "Эльф приобретён";
                case PURCHASE_SLOT ->
                        "Рабочее место открыто";
                case UPGRADE ->
                        "Улучшение приобретено";
                case SET_GIFT_SETTINGS -> "Настройки упаковки сохранены";
                case SET_PAUSED ->
                        payload.isPaused()
                                ? "Работа приостановлена"
                                : "Работа продолжена";
                case CLOSE ->
                        null;
            };
        }

        return switch (status) {
            case NOT_ENOUGH_CURRENCY ->
                    "Недостаточно снежинок";
            case PREVIOUS_SLOT_LOCKED ->
                    "Сначала откройте предыдущее место";
            case SLOT_ALREADY_PURCHASED ->
                    "Рабочее место уже открыто";
            case SLOT_REQUIRES_DONATE ->
                    "Требуется дополнительное рабочее место";
            case SLOT_UNAVAILABLE ->
                    "Рабочее место недоступно";
            case ELF_ALREADY_PRESENT ->
                    "На этом месте уже есть эльф";
            case ELF_NOT_FOUND ->
                    "Эльф не найден";
            case UPGRADE_MAX_LEVEL ->
                    "Улучшение уже максимального уровня";
            case LOCATION_UNAVAILABLE ->
                    "Локация недоступна";
            case SECTION_UNAVAILABLE ->
                    "Секция недоступна";
            case SLOT_NOT_FOUND ->
                    "Рабочее место не найдено";
            case INVALID_REQUEST ->
                    "Действие сейчас недоступно";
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
