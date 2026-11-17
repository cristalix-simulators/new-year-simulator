package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.craft.GiftAssemblyStep;

final class GiftAssemblyVisuals {
    private GiftAssemblyVisuals() {
    }

    static String hold(GiftWrapping wrapping, int completed) {
        switch (wrapping) {
            case SACK: return new String[]{
                "idle_components", "hold_toy", "hold_left", "hold_right", "hold_crossed", "hold_ready"
            }
            [completed];
            case CANDY: return new String[]{
                "hold_open", "hold_wrapped", "hold_left", "hold_ready"
            }
            [completed];
            case PRESS : return completed >= 3 ? "hold_ready" : "hold_aligned";
            default: return new String[]{
                "idle_components", "hold_toy", "hold_left", "hold_right", "hold_back", "hold_front", "hold_ribbon", "hold_ready"
            }
            [completed];
        }
    }

    static String animation(GiftAssemblyStep step) {
        switch (step) {
            case PLACE_TOY: return "toy_place";
            case FILL_SACK: return "toy_drop";
            case FOLD_LEFT: return "fold_left";
            case FOLD_RIGHT: return "fold_right";
            case FOLD_BACK: return "fold_back";
            case FOLD_FRONT: return "fold_front";
            case WRAP_RIBBON: return "ribbon_wrap";
            case TIE_BOW: return "bow_tie";
            case TIGHTEN_LEFT: return "tighten_left";
            case TIGHTEN_RIGHT: return "tighten_right";
            case CROSS_CORDS: return "cross_cords";
            case TIE_KNOT: return "tie_knot";
            case WRAP_CENTER: return "wrap_center";
            default: return null;
        }
    }

    static String instruction(GiftAssemblyStep step) {
        if (step == null) {
            return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_STAGE_DONE_PRESS_CONTINUE;
        }
        switch (step) {
            case PLACE_TOY: case FILL_SACK: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_DRAG_TOY;
            case ALIGN_BOX: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_DRAG_BOX;
            case PRESS_FORCE: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_PRESS;
            case STAMP: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_STAMP;
            case TWIST_LEFT: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_ROTATE_CLOCKWISE;
            case TWIST_RIGHT: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_ROTATE_COUNTERCLOCKWISE;
            case TIGHTEN_LEFT: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_PULL_LEFT_LACE;
            case TIGHTEN_RIGHT: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_PULL_RIGHT_LACE;
            case CROSS_CORDS: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_CROSS_LACES;
            case TIE_KNOT: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_PULL_LOOSE_END;
            case WRAP_RIBBON: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_STRETCH_RIBBON;
            case TIE_BOW: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_TIE_BOW;
            case WRAP_CENTER: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_WRAP_PAPER;
            default: return NewYearI18n.GIFT_GIFT_ASSEMBLY_VISUALS_HINT_FOLD_FLAP;
        }
    }
}
