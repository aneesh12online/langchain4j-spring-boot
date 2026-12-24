package com.example.fernhill.mcp.server;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Exposed through MCP. The same annotation works for local tools. */
public class PartsTools {

    private final Map<String, Integer> stock = new ConcurrentHashMap<>(Map.of(
            "CHAIN-11", 14, "BRAKE-PAD-R", 0, "TYRE-32", 6));

    @Tool(name = "part_stock", value = "Returns how many pieces of a part are in stock")
    public String partStock(@P("part number, for example CHAIN-11") String partNumber) {
        Integer pieces = stock.get(partNumber);
        return pieces == null ? "Unknown part number " + partNumber : pieces + " in stock";
    }

    @Tool(name = "order_part", value = "Orders a part from the supplier")
    public String orderPart(@P("part number") String partNumber, @P("number of pieces") int pieces) {
        return "Ordered " + pieces + " x " + partNumber;
    }
}
