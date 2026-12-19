package com.yammer.ws;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

class RevisionWatchdogTest {

    private final BridgeWsHandler bridgeWs = mock(BridgeWsHandler.class);
    private final OrderWsHandler orderWs = mock(OrderWsHandler.class);
    private final RevisionWatchdog watchdog =
            new RevisionWatchdog("api-00001", "https://example.test/api/", bridgeWs, orderWs);

    @Test
    void keepsSessionsWhileThisRevisionServes() {
        watchdog.evaluate("api-00001");
        watchdog.evaluate("api-00001");
        verify(bridgeWs, never()).closeSessions();
        verify(orderWs, never()).closeSessions();
    }

    @Test
    void oneForeignAnswerIsNotEnough() {
        watchdog.evaluate("api-00002");
        verify(bridgeWs, never()).closeSessions();
    }

    @Test
    void handsOverAfterConsecutiveForeignAnswers() {
        watchdog.evaluate("api-00002");
        watchdog.evaluate("api-00002");
        verify(bridgeWs, times(1)).closeSessions();
        verify(orderWs, times(1)).closeSessions();
    }

    @Test
    void ownAnswerInBetweenResetsTheCount() {
        watchdog.evaluate("api-00002");
        watchdog.evaluate("api-00001");
        watchdog.evaluate("api-00002");
        verify(bridgeWs, never()).closeSessions();
    }

    @Test
    void blankAnswerIsNeverASupersede() {
        watchdog.evaluate("");
        watchdog.evaluate(null);
        watchdog.evaluate(" ");
        verify(bridgeWs, never()).closeSessions();
    }

    @Test
    void doesNothingOutsideCloudRun() {
        RevisionWatchdog local = new RevisionWatchdog("", "", bridgeWs, orderWs);
        local.check();
        verify(bridgeWs, never()).hasSessions();
        verify(bridgeWs, never()).closeSessions();
    }
}
