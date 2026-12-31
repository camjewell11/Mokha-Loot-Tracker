package com.camjewell;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class PanelDataServiceTest {
    private final Map<Integer, Map<String, ItemAggregate>> itemsByWave = new HashMap<>();
    private final Map<Integer, Long> totalsByWave = new HashMap<>();

    @Test
    public void waveTenRowHoldsEveryWaveFromNineUp() {
        addLoot(8, 1);
        addLoot(9, 10);
        addLoot(10, 100);
        addLoot(13, 1000);

        // The panel draws waves 9 and 10 in the same "Wave 9+" row, so 10 is what shows.
        PanelDataService.PanelData data = new PanelDataService().buildPanelData(
                new HashMap<>(),
                itemsByWave,
                totalsByWave,
                itemsByWave,
                totalsByWave,
                new HashMap<>(),
                new HashMap<>(),
                mock(MokhaLootTrackerConfig.class),
                new ValueCalculationService(),
                itemId -> "",
                itemId -> 0,
                itemId -> 0);

        assertEquals(1110, data.claimedItemsByWave.get(10).get("Demon tear").quantity);
        assertEquals(2220L, (long) data.claimedTotalsByWave.get(10));
        assertEquals(1110, data.unclaimedItemsByWave.get(10).get("Demon tear").quantity);
        assertEquals(2220L, (long) data.unclaimedTotalsByWave.get(10));
        assertEquals(1, data.unclaimedItemsByWave.get(8).get("Demon tear").quantity);
        assertEquals(2L, (long) data.unclaimedTotalsByWave.get(8));
    }

    private void addLoot(int wave, int quantity) {
        Map<String, ItemAggregate> items = new HashMap<>();
        items.put("Demon tear", new ItemAggregate("Demon tear", quantity, 2));
        itemsByWave.put(wave, items);
        totalsByWave.put(wave, 2L * quantity);
    }
}
