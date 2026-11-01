package dev.jhonnik.newyear.gift.craft;

import dev.jhonnik.newyear.gift.GiftWrapping;
import static dev.jhonnik.newyear.gift.craft.GiftAssemblyStep.*;

public final class GiftAssemblyRecipe {
    private GiftAssemblyRecipe() {
    }

    public static GiftAssemblyStep[] steps(GiftWrapping wrapping) {
        switch (wrapping.canonical()) {
            case SACK: return new GiftAssemblyStep[]{
                FILL_SACK, TIGHTEN_LEFT, TIGHTEN_RIGHT, CROSS_CORDS, TIE_KNOT
            };
            case PRESS: return new GiftAssemblyStep[]{
                ALIGN_BOX, PRESS_FORCE, STAMP
            };
            case CANDY: return new GiftAssemblyStep[]{
                WRAP_CENTER, TWIST_LEFT, TWIST_RIGHT
            };
            default: return new GiftAssemblyStep[]{
                PLACE_TOY, FOLD_LEFT, FOLD_RIGHT, FOLD_BACK, FOLD_FRONT, WRAP_RIBBON, TIE_BOW
            };
        }
    }

    public static boolean isBoxAligned(double x, double z, double tolerance) {
        return Double.isFinite(x) && Double.isFinite(z) && Double.isFinite(tolerance)
                && tolerance >= 0 && Math.abs(x) <= tolerance && Math.abs(z) <= tolerance;
    }

    public static int pageEnd(GiftWrapping wrapping, int page) {
        switch (wrapping.canonical()) {
            case SACK: return new int[]{
                1, 3, 5
            }
            [page];
            case PRESS: case CANDY: return page + 1;
            default: return new int[]{
                1, 5, 7
            }
            [page];
        }
    }

    public static String pageTitle(GiftWrapping wrapping, int page) {
        switch (wrapping.canonical()) {
            case SACK: return new String[]{
                "Наполните мешочек", "Стяните горловину", "Завяжите узел"
            }
            [page];
            case PRESS: return new String[]{
                "Выровняйте коробку", "Удержите усилие", "Поставьте печать"
            }
            [page];
            case CANDY: return new String[]{
                "Оберните игрушку", "Закрутите левый край", "Закрутите правый край"
            }
            [page];
            default: return new String[]{
                "Положите игрушку", "Сложите коробку", "Завяжите ленту"
            }
            [page];
        }
    }
}
