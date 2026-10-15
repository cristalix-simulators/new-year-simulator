package dev.jhonnik.newyear.gift.delivery.order.history;

import com.mongodb.client.model.Indexes;
import dev.jhonnik.newyear.gift.delivery.order.menu.DeliveryOrderView;
import org.bson.Document;
import reactor.core.publisher.Mono;
import ru.cristalix.core.database.FindOptions;
import ru.cristalix.core.database.document.IDocument;
import ru.cristalix.core.database.nosql.mongo.MongoDatabase;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class DeliveryHistoryRepository {

    private static final int PAGE_SIZE = 20;

    private final MongoDatabase database;
    private final String collectionName;
    private final ObjectMapper objectMapper;

    public DeliveryHistoryRepository(MongoDatabase database, String collectionName, ObjectMapper objectMapper) {
        this.database = database;
        this.collectionName = collectionName;
        this.objectMapper = objectMapper;
    }

    public CompletableFuture<Void> createIndexes() {
        return Mono.from(
                database.getDatabase()
                        .getCollection(collectionName)
                        .createIndex(Indexes.compoundIndex(
                                Indexes.ascending("playerId"),
                                Indexes.descending("sortKey")
                        ))
        ).then().toFuture();
    }

    public CompletableFuture<Void> save(UUID playerId, DeliveryOrderView entry) {
        try {
            String documentId = playerId + ":" + entry.getId();

            IDocument entryDocument = database.createDocument().fromJson(objectMapper.writeValueAsString(entry));

            IDocument document = database.createDocument()
                    .put("playerId", playerId.toString())
                    .put("sortKey", sortKey(entry))
                    .put("entry", entryDocument.toMap());

            IDocument query = database.createDocument().put("_id", documentId);

            IDocument update = database.createDocument().put("$setOnInsert", document.toMap());

            return database.upsert(collectionName, query, update)
                    .thenApply(ignored -> null);
        } catch (RuntimeException exception) {
            return CompletableFuture.failedFuture(exception);
        }
    }

    public CompletableFuture<Page> loadPage(UUID playerId, String cursor) {
        if (cursor != null && !validCursor(cursor)) {
            return CompletableFuture.failedFuture(
                    new IllegalArgumentException(
                            "Invalid delivery history cursor"
                    )
            );
        }

        IDocument query = database.createDocument().put("playerId", playerId.toString());

        if (cursor != null) {
            query.lessThan("sortKey", cursor);
        }

        FindOptions options = FindOptions.builder()
                .limit(PAGE_SIZE + 1)
                .sort(database.createDocument().put("sortKey", -1))
                .build();

        CompletableFuture<Long> totalFuture = Mono.from(
                database.getDatabase()
                        .getCollection(collectionName)
                        .countDocuments(new Document("playerId", playerId.toString()))
        ).toFuture();

        return database.find(collectionName, query, options)
                .thenCombine(totalFuture, (documents, total) -> {
                    List<DeliveryOrderView> entries = new ArrayList<>();
                    String nextCursor = null;

                    for (IDocument document : documents) {
                        if (entries.size() == PAGE_SIZE) {
                            break;
                        }

                        entries.add(objectMapper.readValue(
                                document.getDocument("entry").toJson(),
                                DeliveryOrderView.class
                        ));

                        nextCursor = document.getString("sortKey");
                    }

                    return new Page(
                            entries,
                            nextCursor,
                            documents.size() > PAGE_SIZE,
                            total
                    );
                });
    }

    private static String sortKey(DeliveryOrderView entry) {
        return String.format(
                Locale.ROOT,
                "%019d:%s",
                entry.getFinishedAtMillis(),
                entry.getId()
        );
    }

    private static boolean validCursor(String cursor) {
        if (!cursor.matches("[0-9]{19}:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")) {
            return false;
        }

        try {
            Long.parseLong(cursor.substring(0, 19));
            UUID.fromString(cursor.substring(20));
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public record Page(
            List<DeliveryOrderView> entries,
            String cursor,
            boolean hasMore,
            long total
    ) {
    }
}