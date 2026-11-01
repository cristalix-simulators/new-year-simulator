package dev.jhonnik.newyear.gift.craft.menu;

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
            return "Этап завершен. Нажмите «Продолжить».";
        }
        switch (step) {
            case PLACE_TOY: case FILL_SACK: return "Зажмите ЛКМ на игрушке.\nПеренесите ее в отмеченную область\nи отпустите кнопку.";
            case ALIGN_BOX: return "Зажмите ЛКМ на коробке.\nПеренесите ее в контур.\nОтпустите в зеленой области.";
            case PRESS_FORCE: return "Зажимайте ЛКМ на кнопке пресса\nдля усиления. Отпускайте\nдля ослабления.";
            case STAMP: return "Нажмите «Печать», когда\nуказатель окажется\nв зеленой зоне.";
            case TWIST_LEFT: return "Зажмите круглую точку.\nВращайте по часовой стрелке.\nМожно отпускать и продолжать.";
            case TWIST_RIGHT: return "Зажмите круглую точку.\nВращайте против часовой стрелки.\nЛевый край уже зафиксирован.";
            case TIGHTEN_LEFT: return "Потяните левый шнурок\nдо отметки и отпустите ЛКМ.";
            case TIGHTEN_RIGHT: return "Потяните правый шнурок\nдо отметки и отпустите ЛКМ.";
            case CROSS_CORDS: return "Перенесите левый конец\nповерх правого шнурка.";
            case TIE_KNOT: return "Вытяните свободный конец\nвниз через отмеченную петлю.";
            case WRAP_RIBBON: return "Зажмите конец ленты\nи протяните через коробку\nдо противоположной отметки.";
            case TIE_BOW: return "Перенесите левую петлю\nк правой, чтобы завязать бант.";
            case WRAP_CENTER: return "Зажмите край бумаги.\nПротяните его через игрушку\nдо противоположной отметки.";
            default: return "Зажмите подсвеченный клапан.\nПеренесите его к отметке\nи отпустите ЛКМ.";
        }
    }
}
