package com.editor.execution.service;

import com.editor.execution.dto.ExecutionRequest;
import com.editor.execution.dto.ExecutionResult;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ExecutionBenchmarkTest {

    @Test
    void benchmarkConcurrentCodeExecutions_16ParallelRuns() throws Exception {
        DockerExecutionService service = new DockerExecutionService(null);
        ReflectionTestUtils.setField(service, "timeoutSeconds", 10);
        ReflectionTestUtils.setField(service, "memoryLimitMb", 256L);

        final int concurrency = 16;
        ExecutorService pool = Executors.newFixedThreadPool(concurrency);
        CountDownLatch ready = new CountDownLatch(concurrency);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<ExecutionResult>> futures = new ArrayList<>(concurrency);

        for (int i = 0; i < concurrency; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await(10, TimeUnit.SECONDS);
                if (idx % 2 == 0) {
                    return service.executeCode(new ExecutionRequest("python", "print(" + idx + " * 2)", null));
                }
                return service.executeCode(new ExecutionRequest("javascript", "console.log(" + idx + " * 2);", null));
            }));
        }

        assertTrue(ready.await(10, TimeUnit.SECONDS));
        long wallStart = System.nanoTime();
        start.countDown();

        List<Long> durationsMs = new ArrayList<>(concurrency);
        for (int i = 0; i < concurrency; i++) {
            ExecutionResult res = futures.get(i).get(20, TimeUnit.SECONDS);
            assertEquals("SUCCESS", res.getStatus(), "Run " + i + " failed: " + res.getStderr());
            assertEquals(String.valueOf(i * 2), res.getStdout().trim());
            durationsMs.add(res.getExecutionTimeMs());
        }

        long wallMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - wallStart);
        pool.shutdown();

        durationsMs.sort(Long::compareTo);
        double avgMs = durationsMs.stream().mapToLong(Long::longValue).average().orElse(0);
        long p95Ms = durationsMs.get((int) Math.floor(0.95 * (durationsMs.size() - 1)));
        double throughput = (concurrency * 1000.0) / Math.max(1, wallMs);

        System.out.printf(
                "[BENCHMARK][EXECUTION-ENGINE] concurrency=%d succeeded=%d wallMs=%.0f throughput=%.2f/s avgMs=%.1f p95Ms=%d%n",
                concurrency, durationsMs.size(), (double) wallMs, throughput, avgMs, p95Ms
        );
    }
}
