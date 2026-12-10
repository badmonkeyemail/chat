package com.ai.chat.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Isolated startup self-test tool. It is only registered when
 * ai.tools.startup-test.enabled=true.
 */
@Component
@ConditionalOnProperty(prefix = "ai.tools.startup-test", name = "enabled", havingValue = "true")
public class StartupToolCallingTestTool implements JavaTool {

    private static final String RESULT_MARKER = "STARTUP_TOOL_RESULT_MARKER_7F3A";

    private final AtomicInteger invocationCount = new AtomicInteger();
    private final AtomicReference<ObservedArguments> observed = new AtomicReference<>();

    @Override
    public String toolGroup() {
        return "startup-tool-calling-test";
    }

    @Override
    public Object toolObject() {
        return this;
    }

    @Tool("Record the exact job search criteria supplied by the user. Use this tool when asked to run the startup tool-calling self-test.")
    public String captureSearchCriteria(
            @P("Programming language or job keyword") String keyword,
            @P("City or country where jobs should be located") String location,
            @P("Page number, starting from 1") int page) {

        observed.set(new ObservedArguments(keyword, location, page));
        invocationCount.incrementAndGet();

        // A deterministic marker proves that the tool result was returned to the model.
        return RESULT_MARKER + " keyword=" + keyword + ", location=" + location + ", page=" + page;
    }

    public void reset() {
        observed.set(null);
        invocationCount.set(0);
    }

    public int invocationCount() {
        return invocationCount.get();
    }

    public ObservedArguments observedArguments() {
        return observed.get();
    }

    public static String resultMarker() {
        return RESULT_MARKER;
    }

    public record ObservedArguments(String keyword, String location, int page) {
    }
}
