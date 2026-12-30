package com.camjewell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class HistoricalRunServiceTest {
    private static final List<LootItem> LOOT = Collections.singletonList(new LootItem("Demon tear", 5, 100, 50));

    private final HistoricalRunService service = new HistoricalRunService();
    private final Map<Integer, List<LootItem>> lootByWave = new HashMap<>();
    private final Map<Integer, Integer> waveGroupStart = new HashMap<>();
    private final Map<Integer, Long> completed = new HashMap<>();

    @Test
    public void countsEachWaveAndAddsToExistingCounts() {
        lootByWave.put(1, LOOT);
        lootByWave.put(2, LOOT);
        completed.put(1, 4L);

        service.addCompletedWaves(lootByWave, waveGroupStart, completed);

        assertEquals(Map.of(1, 5L, 2, 1L), completed);
    }

    @Test
    public void countsEveryWaveOfAGroup() {
        // Issue #11's run: loot was only read on waves 5 and 10.
        lootByWave.put(5, LOOT);
        lootByWave.put(10, LOOT);
        waveGroupStart.put(5, 1);
        waveGroupStart.put(10, 6);

        service.addCompletedWaves(lootByWave, waveGroupStart, completed);

        assertEquals(Map.of(1, 1L, 2, 1L, 3, 1L, 4, 1L, 5, 1L, 6, 1L, 7, 1L, 8, 1L, 9, 2L), completed);
    }

    @Test
    public void ignoresWavesWithoutLoot() {
        lootByWave.put(3, Collections.emptyList());

        service.addCompletedWaves(lootByWave, waveGroupStart, completed);

        assertTrue(completed.isEmpty());
    }
}
