package dev.jhonnik.newyear.player.persistence;

import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import dev.matswuuu.simulator.player.persistence.PlayerInventoryDocument;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;

import java.util.ArrayList;
import java.util.List;

/** Drops removed items before Jackson attempts to resolve their retired type IDs. */
public final class NewYearInventoryDocumentDeserializer extends ValueDeserializer<PlayerInventoryDocument> {
    @Override
    public PlayerInventoryDocument deserialize(JsonParser parser, DeserializationContext context)
            throws JacksonException {
        JsonNode root = parser.readValueAsTree();
        PlayerInventoryDocument document = new PlayerInventoryDocument();
        JsonNode sections = root.get("items");
        if (sections == null || sections.isNull()) return document;

        for (var section : sections.properties()) {
            List<GameObjectDocument<?>> items = new ArrayList<>();
            for (JsonNode item : section.getValue()) {
                JsonNode type = item.get("type");
                if (type != null && "artifact".equals(type.asString())) continue;
                items.add(context.readTreeAsValue(item, GameObjectDocument.class));
            }
            if (!items.isEmpty()) document.getItems().put(section.getKey(), items);
        }
        return document;
    }
}
