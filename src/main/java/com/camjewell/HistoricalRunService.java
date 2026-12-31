package com.camjewell;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

class HistoricalRunService {
    /** Returns the waves not yet archived and marks them as archived. */
    Map<Integer, List<LootItem>> takeUnarchivedLoot(
            Map<Integer, List<LootItem>> lootByWave,
            Set<Integer> archivedWaves) {
        Map<Integer, List<LootItem>> unarchived = new HashMap<>(lootByWave);
        unarchived.keySet().removeAll(archivedWaves);
        archivedWaves.addAll(unarchived.keySet());
        return unarchived;
    }

    /** Returns the quantities used since the last call and marks them as archived. */
    Map<Integer, Integer> takeUnarchivedSupplies(
            Map<Integer, Integer> consumed,
            Map<Integer, Integer> archivedSupplies) {
        Map<Integer, Integer> unarchived = new HashMap<>();
        for (Map.Entry<Integer, Integer> entry : consumed.entrySet()) {
            int quantity = entry.getValue() - archivedSupplies.getOrDefault(entry.getKey(), 0);
            if (quantity != 0) {
                unarchived.put(entry.getKey(), quantity);
            }
        }
        archivedSupplies.putAll(consumed);
        return unarchived;
    }

    long applyClaimedLoot(
            Map<Integer, List<LootItem>> lootByWave,
            Map<Integer, Long> historicalClaimedByWave,
            Map<Integer, Map<String, ItemAggregate>> historicalClaimedItemsByWave) {
        long claimedValue = 0L;

        for (Map.Entry<Integer, List<LootItem>> entry : lootByWave.entrySet()) {
            int wave = entry.getKey();
            long waveValue = 0L;

            Map<String, ItemAggregate> waveItems = historicalClaimedItemsByWave
                    .computeIfAbsent(wave, k -> new HashMap<>());

            for (LootItem item : entry.getValue()) {
                waveValue += item.value;
                int pricePerItem = item.quantity > 0 ? item.value / item.quantity : 0;
                int haPricePerItem = item.quantity > 0 ? item.haValue / item.quantity : 0;

                if (waveItems.containsKey(item.name)) {
                    waveItems.get(item.name).add(item.quantity, pricePerItem, haPricePerItem);
                } else {
                    waveItems.put(item.name,
                            new ItemAggregate(item.name, item.quantity, pricePerItem,
                                    haPricePerItem));
                }
            }

            claimedValue += waveValue;
            historicalClaimedByWave.put(wave,
                    historicalClaimedByWave.getOrDefault(wave, 0L) + waveValue);
        }

        return claimedValue;
    }

    void moveCurrentRunUnclaimedToHistorical(
            Map<Integer, List<LootItem>> lootByWave,
            Map<Integer, Long> historicalUnclaimedByWave,
            Map<Integer, Map<String, ItemAggregate>> historicalUnclaimedItemsByWave) {
        for (int wave = 1; wave <= 100; wave++) {
            List<LootItem> items = lootByWave.get(wave);
            if (items == null || items.isEmpty()) {
                continue;
            }

            long currentWaveTotal = historicalUnclaimedByWave.getOrDefault(wave, 0L);
            long newTotal = currentWaveTotal;
            Map<String, ItemAggregate> waveItems = historicalUnclaimedItemsByWave
                    .getOrDefault(wave, new HashMap<>());

            for (LootItem item : items) {
                newTotal += item.value;
                int pricePerItem = item.quantity > 0 ? item.value / item.quantity : 0;
                int haPricePerItem = item.quantity > 0 ? item.haValue / item.quantity : 0;

                if (waveItems.containsKey(item.name)) {
                    waveItems.get(item.name).add(item.quantity, pricePerItem, haPricePerItem);
                } else {
                    waveItems.put(item.name,
                            new ItemAggregate(item.name, item.quantity, pricePerItem,
                                    haPricePerItem));
                }
            }

            historicalUnclaimedByWave.put(wave, newTotal);
            historicalUnclaimedItemsByWave.put(wave, waveItems);
        }
    }

    /**
     * Adds one completion for every wave cleared this run. Waves passed without
     * opening the loot window have their loot stored under a later wave, so the
     * whole group is counted. Waves 9 and up share key 9.
     */
    void addCompletedWaves(
            Map<Integer, List<LootItem>> lootByWave,
            Map<Integer, Integer> waveGroupStart,
            Map<Integer, Long> completedByWave) {
        for (Map.Entry<Integer, List<LootItem>> entry : lootByWave.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }

            int lastWave = entry.getKey();
            int firstWave = Math.max(1, waveGroupStart.getOrDefault(lastWave, lastWave));
            for (int wave = firstWave; wave <= lastWave; wave++) {
                completedByWave.merge(Math.min(wave, 9), 1L, Long::sum);
            }
        }
    }

    boolean restoreCurrentRunLootJsonAsUnclaimed(
            String currentRunJson,
            Gson gson,
            Map<Integer, List<LootItem>> lootByWave,
            Map<Integer, Long> historicalUnclaimedByWave,
            Map<Integer, Map<String, ItemAggregate>> historicalUnclaimedItemsByWave) {
        if (currentRunJson == null || currentRunJson.isEmpty() || currentRunJson.equals("{}")) {
            return false;
        }

        Type type = new TypeToken<Map<Integer, List<LootItem>>>() {
        }.getType();
        Map<Integer, List<LootItem>> loaded = gson.fromJson(currentRunJson, type);
        if (loaded == null || loaded.isEmpty()) {
            return false;
        }

        lootByWave.putAll(loaded);
        moveCurrentRunUnclaimedToHistorical(lootByWave, historicalUnclaimedByWave, historicalUnclaimedItemsByWave);
        lootByWave.clear();
        return true;
    }
}
