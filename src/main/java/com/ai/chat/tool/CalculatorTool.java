package com.ai.chat.tool;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

/** Small example of a Java tool registered automatically by ToolRegistry. */
@Component
public class CalculatorTool implements JavaTool {

    @Override
    public String toolGroup() { return "calculator"; }

    @Override
    public Object toolObject() { return this; }

    @Tool("Add two numbers and return the result.")
    public double add(@P("First number") double left, @P("Second number") double right) {
        return left + right;
    }

    @Tool("Multiply two numbers and return the result.")
    public double multiply(@P("First number") double left, @P("Second number") double right) {
        return left * right;
    }
}
