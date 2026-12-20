package com.editor.core.websocket;

import com.editor.core.config.WebSocketConfig;
import com.editor.core.service.DocumentSyncService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = WebSocketSyncBenchmarkTest.TestApp.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class WebSocketSyncBenchmarkTest {

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            JpaRepositoriesAutoConfiguration.class,
            MongoAutoConfiguration.class,
            MongoDataAutoConfiguration.class,
            MongoRepositoriesAutoConfiguration.class,
            RedisAutoConfiguration.class,
            RedisRepositoriesAutoConfiguration.class,
            SecurityAutoConfiguration.class
    })
    @Import({WebSocketConfig.class, DocumentSyncHandler.class, WebSocketEventListener.class})
    static class TestApp {
    }

    @MockitoBean
    private DocumentSyncService documentSyncService;

    @LocalServerPort
    private int port;

    @Test
    void benchmarkConcurrentStompSyncLatency_60Clients() throws Exception {
        final int clientCount = 60;
        final int expectedDeliveries = clientCount * clientCount; // 60 senders x 60 subscribers = 3,600 broadcasts
        final String workspaceId = "bench-room";

        CountDownLatch connectLatch = new CountDownLatch(clientCount);
        CountDownLatch messageLatch = new CountDownLatch(expectedDeliveries);
        List<Long> latenciesNanos = Collections.synchronizedList(new ArrayList<>(expectedDeliveries));
        List<StompSession> sessions = Collections.synchronizedList(new ArrayList<>(clientCount));

        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());
        String wsUrl = "ws://localhost:" + port + "/ws/raw";

        try {
            ExecutorService connectPool = Executors.newFixedThreadPool(16);
            for (int i = 0; i < clientCount; i++) {
                connectPool.submit(() -> {
                    try {
                        StompSession session = stompClient.connectAsync(wsUrl, new StompSessionHandlerAdapter() {
                        }).get(15, TimeUnit.SECONDS);

                        session.subscribe("/topic/workspace/" + workspaceId + "/sync", new StompFrameHandler() {
                            @Override
                            public Type getPayloadType(StompHeaders headers) {
                                return Map.class;
                            }

                            @Override
                            @SuppressWarnings("unchecked")
                            public void handleFrame(StompHeaders headers, Object payload) {
                                Map<String, Object> body = (Map<String, Object>) payload;
                                Number sentAt = (Number) body.get("sentAtNanos");
                                if (sentAt != null) {
                                    latenciesNanos.add(System.nanoTime() - sentAt.longValue());
                                    messageLatch.countDown();
                                }
                            }
                        });
                        sessions.add(session);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    } finally {
                        connectLatch.countDown();
                    }
                });
            }

            assertTrue(connectLatch.await(30, TimeUnit.SECONDS), "All 60 STOMP clients should connect");
            assertEquals(clientCount, sessions.size());
            // Allow broker subscription registration to settle before burst
            Thread.sleep(300);

            String sampleUpdate = Base64.getEncoder().encodeToString("yjs-delta-payload".getBytes());
            ExecutorService sendPool = Executors.newFixedThreadPool(16);
            for (int i = 0; i < clientCount; i++) {
                final int idx = i;
                sendPool.submit(() -> {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("type", "update");
                    payload.put("senderId", "user-" + idx);
                    payload.put("update", sampleUpdate);
                    payload.put("sentAtNanos", System.nanoTime());
                    sessions.get(idx).send("/app/workspace/" + workspaceId + "/sync", payload);
                });
            }

            boolean allDelivered = messageLatch.await(30, TimeUnit.SECONDS);
            sendPool.shutdown();
            connectPool.shutdown();

            assertTrue(allDelivered, "Expected all " + expectedDeliveries + " broadcast deliveries, got " + latenciesNanos.size());

            List<Double> sortedMs = latenciesNanos.stream()
                    .map(ns -> ns / 1_000_000.0)
                    .sorted()
                    .toList();

            double avgMs = sortedMs.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double p95Ms = sortedMs.get((int) Math.floor(0.95 * (sortedMs.size() - 1)));
            double maxMs = sortedMs.get(sortedMs.size() - 1);

            System.out.printf(
                    "[BENCHMARK][STOMP-SYNC] clients=%d deliveries=%d avgMs=%.2f p95Ms=%.2f maxMs=%.2f%n",
                    clientCount, sortedMs.size(), avgMs, p95Ms, maxMs
            );

            assertEquals(expectedDeliveries, sortedMs.size());
        } finally {
            for (StompSession s : sessions) {
                if (s.isConnected()) {
                    s.disconnect();
                }
            }
            stompClient.stop();
        }
    }
}
