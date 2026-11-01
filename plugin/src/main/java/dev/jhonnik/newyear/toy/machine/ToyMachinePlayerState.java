package dev.jhonnik.newyear.toy.machine;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
public class ToyMachinePlayerState {
    private int freeTokens = -1;
    private boolean sharedFreeTokensInitialized;
    private int paidTokens;
    private Map<Integer, Integer> paidTokensByLevel = new HashMap<>();
    private long freeProgressMillis;
    private Map<String, List<String>> boards = new HashMap<>();
    private Map<String, FreeTokens> freeByMachine = new HashMap<>();

    @Data
    public static class FreeTokens {
        private int tokens;
        private long progressMillis;
        public FreeTokens copy() {
            FreeTokens copy = new FreeTokens();
            copy.tokens = tokens;
            copy.progressMillis = progressMillis;
            return copy;
        }
    }

    public ToyMachinePlayerState copy() {
        ToyMachinePlayerState copy = new ToyMachinePlayerState();
        copy.freeTokens = freeTokens;
        copy.sharedFreeTokensInitialized = sharedFreeTokensInitialized;
        copy.paidTokens = paidTokens;
        if (paidTokensByLevel != null) {
            copy.paidTokensByLevel.putAll(paidTokensByLevel);
        }
        copy.freeProgressMillis = freeProgressMillis;
        if (boards != null) {
            boards.forEach((key, value) -> copy.boards.put(key, new ArrayList<>(value)));
        }
        if (freeByMachine != null) {
            freeByMachine.forEach((key, value) -> copy.freeByMachine.put(key, value.copy()));
        }
        return copy;
    }
}
