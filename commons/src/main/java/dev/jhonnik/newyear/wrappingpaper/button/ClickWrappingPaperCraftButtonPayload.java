package dev.jhonnik.newyear.wrappingpaper.button;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClickWrappingPaperCraftButtonPayload {

    private UUID buttonId;
}