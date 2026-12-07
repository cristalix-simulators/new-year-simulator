package dev.jhonnik.newyear.elf.menu;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.donate.payload.RequestDonateProductPayload;
import gg.cristalix.enginex.Enginex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

/**
 * Price requests of the donate products shown in the elf menu.
 */
final class ElfDonatePrices {

    private static final long REQUEST_TIMEOUT_MILLIS = 10_000L;
    private static final String REQUEST_CHANNEL = "sim:req-don-prod";
    private static final String RESPONSE_CHANNEL = "sim:res-don-prod";

    private final Map<CompletableFuture<RequestDonateProductPayload>, Long> deadlines = new HashMap<>();
    /**
     * The answer carries only the product id, so one request per product is in flight at a time.
     */
    private final Map<String, CompletableFuture<RequestDonateProductPayload>> requests = new HashMap<>();

    /**
     * Fails the requests that got no answer in time. Runs on the client tick, no extra thread.
     */
    void expire() {
        if (deadlines.isEmpty()) {
            return;
        }

        long now = System.currentTimeMillis();
        for (Map.Entry<CompletableFuture<RequestDonateProductPayload>, Long> entry : new ArrayList<>(deadlines.entrySet())) {
            if (now >= entry.getValue()) {
                entry.getKey().completeExceptionally(new TimeoutException("Elf donate request timed out"));
            }
        }
    }

    CompletableFuture<RequestDonateProductPayload> request(String productId) {
        CompletableFuture<RequestDonateProductPayload> pending = requests.get(productId);
        if (pending != null && !pending.isDone()) {
            return pending;
        }

        MessageService service = MessageService.get();
        CompletableFuture<RequestDonateProductPayload> future = new CompletableFuture<>();
        requests.put(productId, future);

        PayloadListener<RequestDonateProductPayload> listener = new PayloadListener<RequestDonateProductPayload>() {
            @Override
            public Class<RequestDonateProductPayload> getPayloadType() {
                return RequestDonateProductPayload.class;
            }

            @Override
            public String getChannel() {
                return RESPONSE_CHANNEL;
            }

            @Override
            public void onReceived(RequestDonateProductPayload response) {
                if (productId.equals(response.getProductId())
                        && response.getCount() == 1) {
                    future.complete(response);
                }
            }
        };

        service.registerListener(listener);
        deadlines.put(future, System.currentTimeMillis() + REQUEST_TIMEOUT_MILLIS);

        future.whenComplete((response, error) -> Enginex.getMinecraft().execute(() -> {
            deadlines.remove(future);
            requests.remove(productId, future);
            service.unregisterListener(listener);
        }));

        service.sendJson(REQUEST_CHANNEL, new RequestDonateProductPayload(productId, 1));

        return future;
    }
}
