package com.camjewell;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.junit.Test;

import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

public class HighscoresSyncServiceTest {
    private static final String[] LEVEL_LABELS = {
            "Level 1", "Level 2", "Level 3", "Level 4", "Level 5", "Level 6", "Level 7", "Level 8", "Level 8+"
    };
    private static final String[] TYPICAL_TIMES = {
            "1:16", "1:20", "1:31", "1:45", "2:02", "2:15", "2:40", "-", "-"
    };

    @Test
    public void countsAndTotalAreNotReadAsDeepWaves() {
        // "82" used to be read as wave 8 x2, and the total "478" as wave 47 x8.
        String[] counts = { "101", "100", "92", "82", "54", "36", "13", "0", "0" };

        assertEquals(
                completions(101, 100, 92, 82, 54, 36, 13, 0, 0),
                parseScoreboard("478", counts, TYPICAL_TIMES));
    }

    @Test
    public void totalWithThousandsSeparatorIsNotReadAsLevelOne() {
        // "1,394" used to be read as wave 1 x394.
        String[] counts = { "273", "267", "242", "209", "183", "148", "71", "1", "0" };

        assertEquals(
                completions(273, 267, 242, 209, 183, 148, 71, 1, 0),
                parseScoreboard("1,394", counts, TYPICAL_TIMES));
    }

    @Test
    public void completionTimesAreNotReadAsCounts() {
        // "3:45" used to be read as wave 3 x45, and "9:30" as wave 9 x30.
        String[] counts = { "5", "4", "3", "2", "1", "1", "1", "1", "0" };
        String[] times = { "1:16", "2:40", "3:45", "4:10", "5:05", "6:20", "7:15", "9:30", "-" };

        assertEquals(
                completions(5, 4, 3, 2, 1, 1, 1, 1, 0),
                parseScoreboard("18", counts, times));
    }

    /** Expected result, in scoreboard order. Level 8+ is stored under key 9. */
    private static Map<Integer, Long> completions(long... countsByLevel) {
        Map<Integer, Long> expected = new HashMap<>();
        for (int i = 0; i < countsByLevel.length; i++) {
            expected.put(i + 1, countsByLevel[i]);
        }
        return expected;
    }

    /**
     * Mirrors the in-game DomScoreboard.PERSONAL layer: every label, count and time
     * is its own static child, in this order.
     */
    private static Map<Integer, Long> parseScoreboard(String total, String[] counts, String[] times) {
        List<Widget> children = new ArrayList<>();
        children.add(textWidget("Personal"));
        children.add(textWidget("Completions"));
        children.add(textWidget("Times"));
        children.add(textWidget("Total"));
        children.add(textWidget(total));
        for (int i = 0; i < LEVEL_LABELS.length; i++) {
            children.add(textWidget(LEVEL_LABELS[i]));
            children.add(textWidget(counts[i]));
            children.add(textWidget(times[i]));
        }

        Widget personal = mock(Widget.class);
        when(personal.getStaticChildren()).thenReturn(children.toArray(new Widget[0]));
        Client client = mock(Client.class);
        when(client.getWidget(InterfaceID.DomScoreboard.PERSONAL)).thenReturn(personal);

        HighscoresSyncService service = new HighscoresSyncService(
                client, null, Function.identity(), new HashMap<>(), new HashMap<>(), new HashMap<>());
        return service.parseWaveCompletionsFromDomScoreboard();
    }

    private static Widget textWidget(String text) {
        Widget widget = mock(Widget.class);
        when(widget.getText()).thenReturn(text);
        return widget;
    }
}
