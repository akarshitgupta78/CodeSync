package com.editor.execution.service;

import com.editor.execution.dto.ExecutionRequest;
import com.editor.execution.dto.ExecutionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class DockerExecutionServiceTest {

    private DockerExecutionService executionService;

    @BeforeEach
    void setUp() {
        executionService = new DockerExecutionService(null);
        ReflectionTestUtils.setField(executionService, "timeoutSeconds", 10);
        ReflectionTestUtils.setField(executionService, "memoryLimitMb", 256L);
    }

    @Test
    void executeCode_pythonSuccess_returnsStdout() {
        ExecutionResult res = executionService.executeCode(new ExecutionRequest("python", "print(2 + 3)", null));

        assertEquals("SUCCESS", res.getStatus());
        assertEquals(0, res.getExitCode());
        assertEquals("5", res.getStdout().trim());
    }

    @Test
    void executeCode_javascriptSuccess_returnsStdout() {
        ExecutionResult res = executionService.executeCode(new ExecutionRequest("javascript", "console.log(6 * 7);", null));

        assertEquals("SUCCESS", res.getStatus());
        assertEquals(0, res.getExitCode());
        assertEquals("42", res.getStdout().trim());
    }

    @Test
    void executeCode_pythonSyntaxOrRuntimeError_returnsErrorStatus() {
        ExecutionResult res = executionService.executeCode(new ExecutionRequest("python", "print(undefined_var)", null));

        assertEquals("ERROR", res.getStatus());
        assertNotEquals(0, res.getExitCode());
        assertTrue(res.getStderr().contains("NameError"));
    }

    @Test
    void executeCode_unsupportedLanguage_returnsError() {
        ExecutionResult res = executionService.executeCode(new ExecutionRequest("rust", "fn main() {}", null));

        assertEquals("ERROR", res.getStatus());
        assertEquals(1, res.getExitCode());
        assertTrue(res.getStderr().contains("Language not supported"));
    }

    @Test
    void executeCode_infiniteSleep_enforcesTimeout() {
        ReflectionTestUtils.setField(executionService, "timeoutSeconds", 1);

        ExecutionResult res = executionService.executeCode(
                new ExecutionRequest("python", "import time\ntime.sleep(5)", null));

        assertEquals("TIMED_OUT", res.getStatus());
        assertEquals(-1, res.getExitCode());
        assertTrue(res.getStderr().contains("timed out"));
    }
}
