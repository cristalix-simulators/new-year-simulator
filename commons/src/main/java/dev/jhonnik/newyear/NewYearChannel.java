package dev.jhonnik.newyear;

import lombok.experimental.UtilityClass;

import java.util.HashSet;
import java.util.Set;

@UtilityClass
public class NewYearChannel {

    private final Set<String> REGISTERED_CHANNELS = new HashSet<>();
    public final String NAMESPACE = "sim";
    public final String PREFIX = NAMESPACE + ":";

    public final String OPEN_TOOL_UPGRADE_MENU = register("open-tool-upgrade");
    public final String BUY_TOOL_UPGRADE = register("buy-tool-upgrade");

    public final String OPEN_WRAPPING_PAPER_CRAFT_MENU = register("open-wr-craft");
    public final String CREATE_WRAPPING_PAPER_CRAFT = register("create-wr-craft");
    public final String CLICK_WRAPPING_PAPER_CRAFT_BUTTON = register("wr-craft-click");
    public final String CLOSE_WRAPPING_PAPER_CRAFT_MENU = register("close-wr-craft");
    public final String UPDATE_WRAPPING_PAPER_CRAFT_MENU = register("update-wr-craft");

    public final String CLICK_GIFT_CRAFT_BUTTON = register("gift-craft-click");
    public final String OPEN_GIFT_CRAFT_MENU = register("gift-craft-open");
    public final String UPDATE_GIFT_CRAFT_MENU = register("gift-craft-upd");
    public final String GIFT_CRAFT_ACTION = register("gift-craft-act");
    public final String GIFT_CRAFT_FINISHED = register("gift-craft-done");
    public final String GIFT_CRAFT_ITEMS_REQUEST = register("gift-craft-items");
    public final String GIFT_CRAFT_ITEMS = register("gift-craft-list");

    public final String CHANNEL_DAY_NIGHT_STATE = register("day-night-state");
    public final String CHANNEL_SNOWFALL = register("snowfall");
    public final String CHANNEL_FLOWER_BLOOM = register("flower-bloom");
    public final String CHANNEL_REF_SETTINGS = register("ref-settings");
    public final String CHANNEL_RESOURCE_PICKUP = register("resource-pickup");

    public final String CHANNEL_TREE_ATTACK = register("tree-attack");
    public final String CHANNEL_TREE_HIT_FEEDBACK = register("tree-hit-feedback");
    public final String CHANNEL_TREE_FOCUS = register("tree-focus");
    public final String CHANNEL_SNOW_FOCUS = register("snow-focus");
    public final String CHANNEL_TOY_MACHINE_USE = register("toy-machine-use");

    public final String CHANNEL_G_DLV_SELECTION = register("g-dlv-selection");
    public final String CHANNEL_G_THROW_INPUT = register("g-throw-input");
    public final String CHANNEL_G_THROW_RESULT = register("g-throw-result");
    public final String CHANNEL_G_THROW_STATE = register("g-throw-state");
    public final String CHANNEL_G_VISUALS = register("g-visuals");
    public final String CHANNEL_G_DLV_SELECT = register("g-dlv-select");

    public final String CHANNEL_GIFT_UP = register("gift-up");
    public final String CHANNEL_GIFT_UP_OPEN = register("gift-up-open");
    public final String CHANNEL_GIFT_UP_UPDATE = register("gift-up-update");

    public final String CHANNEL_ORDERS_MENU = register("orders-menu");
    public final String CHANNEL_ORDERS_REQUEST = register("orders-request");

    public final String CHANNEL_FLOWER_ATTACK = register("flower-attack");
    public final String CHANNEL_FL_ATTACK_STATE = register("fl-attack-state");

    public final String CHANNEL_ELF_MENU_ACTION = register("elf-menu-action");
    public final String CHANNEL_ELF_MENU_STATE = register("elf-menu-state");
    public final String CHANNEL_ELF_ENTITY_MENU = register("elf-entity-menu");

    private String register(String name) {
        String channel = PREFIX + name;
        if (REGISTERED_CHANNELS.contains(channel)) {
            throw new IllegalStateException(String.format("Duplicate channel: %s", channel));
        }

        REGISTERED_CHANNELS.add(channel);
        return channel;
    }

}
