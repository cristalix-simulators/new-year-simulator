package dev.jhonnik.newyear;

import dev.xdark.clientapi.resource.ResourceLocation;
import lombok.experimental.UtilityClass;

import static dev.matswuuu.simulator.SimulatorTexture.BASE;
import static dev.matswuuu.simulator.SimulatorTexture.register;

@UtilityClass
public class NewYearTexture {

    public final ResourceLocation WORLD_BIND = register(BASE + "hotbar/hotbar_swap.png");
    public final ResourceLocation INVENTORY_BIND = register(BASE + "hotbar/hotbar_bag.png");
    public final ResourceLocation INVENTORY_GIFT = register(BASE + "menu/menu_gift.png");
    public final ResourceLocation INVENTORY_TOYS = register(BASE + "menu/menu_toys.png");
    public final ResourceLocation INVENTORY_RESOURCES = register(BASE + "menu/menu_resource.png");
    public final ResourceLocation FORTUNE_WHEEL = register(BASE + "menu/daily_reward_wheel.png");
    public final ResourceLocation INVENTORY_CAT = register(BASE + "menu/menu_cats.png");
    public final ResourceLocation INVENTORY_ARTIFACT = register(BASE + "menu/menu_artifact.png");
    public final ResourceLocation INVENTORY_OTHER = register(BASE + "menu/menu_other.png");
    public final ResourceLocation GIFT_CRAFT_BACKGROUND = register(BASE + "menu/gift-craft-background.png");
}
