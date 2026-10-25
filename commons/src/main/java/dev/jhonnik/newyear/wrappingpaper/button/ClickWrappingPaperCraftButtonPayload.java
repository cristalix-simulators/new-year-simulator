package dev.jhonnik.newyear.wrappingpaper.button;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClickWrappingPaperCraftButtonPayload {

    private UUID buttonId;
}