package com.yammer.ws;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Hands the WebSocket clients over to the new revision after a deploy.
 *
 * <p>Cloud Run keeps a superseded instance alive for as long as it has open requests, and a
 * WebSocket is one request (up to the 1 h timeout). The bridge registry is in-memory, so until
 * the bridges happen to reconnect, the NEW instance sees them as offline and its fiscal
 * receipts sit PENDING, while the OLD one still holds the sockets but gets no traffic.
 *
 * <p>So every instance that holds sockets asks the service's public URL which revision is
 * serving. When the answer is repeatedly a different revision, this instance was superseded:
 * it closes its sockets, the clients reconnect within seconds and land on the serving
 * revision. Safe mid-print: the bridge parks an unsent result and re-sends it after
 * reconnecting, and results are applied from the database, not from instance memory.
 *
 * <p>Inactive when {@code K_REVISION} is not set (local runs, tests).
 */
@Component
@Slf4j
public class RevisionWatchdog {

    /** Consecutive "someone else serves" answers before acting — rides out a deploy in progress. */
    static final int STRIKES_TO_HAND_OVER = 2;

    private final String revision;
    private final String selfUrl;
    private final BridgeWsHandler bridgeWs;
    private final OrderWsHandler orderWs;
    private final RestClient http;

    private int strikes;

    public RevisionWatchdog(
            @Value("${instance.revision:}") String revision,
            @Value("${instance.self-url:}") String selfUrl,
            BridgeWsHandler bridgeWs,
            OrderWsHandler orderWs) {
        this.revision = revision == null ? "" : revision.trim();
        this.selfUrl = selfUrl == null ? "" : selfUrl.trim().replaceAll("/+$", "");
        this.bridgeWs = bridgeWs;
        this.orderWs = orderWs;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    /** This instance's revision name; blank outside Cloud Run. */
    public String revision() {
        return revision;
    }

    @Scheduled(initialDelay = 60_000, fixedDelay = 20_000)
    public void check() {
        if (revision.isEmpty() || selfUrl.isEmpty()) {
            return;
        }
        if (!bridgeWs.hasSessions() && !orderWs.hasSessions()) {
            strikes = 0; // nothing to hand over
            return;
        }
        String serving;
        try {
            serving = fetchServingRevision();
        } catch (Exception e) {
            log.debug("Revision check failed: {}", e.getMessage());
            return; // unknown — neither a strike nor an all-clear
        }
        evaluate(serving);
    }

    /** Package-private for tests: apply one "who serves now?" answer. */
    void evaluate(String serving) {
        if (serving == null || serving.isBlank() || serving.equals(revision)) {
            strikes = 0;
            return;
        }
        if (++strikes < STRIKES_TO_HAND_OVER) {
            return;
        }
        strikes = 0;
        log.warn("Revision '{}' serves now; this instance ('{}') was superseded — closing WebSocket "
                + "sessions so bridges and browsers reconnect to it.", serving, revision);
        bridgeWs.closeSessions();
        orderWs.closeSessions();
    }

    private String fetchServingRevision() {
        JsonNode body = http.get().uri(selfUrl + "/public/instance").retrieve().body(JsonNode.class);
        return body == null ? null : body.path("revision").asText(null);
    }
}
