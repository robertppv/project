package com.catalog.agent.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Thin wrapper over an MCP sync client that lazily connects to the remote MCP server
 * and invokes the catalog tools by name.
 */
@Component
public class McpToolClient {

    private static final Logger log = LoggerFactory.getLogger(McpToolClient.class);

    private final String baseUrl;
    private final String sseEndpoint;
    private final ObjectMapper mapper = new ObjectMapper();

    private volatile McpSyncClient client;

    public McpToolClient(@Value("${mcp.server.base-url}") String baseUrl,
                         @Value("${mcp.server.sse-endpoint:/sse}") String sseEndpoint) {
        this.baseUrl = baseUrl;
        this.sseEndpoint = sseEndpoint;
    }

    private synchronized McpSyncClient client() {
        if (client == null) {
            log.info("Connecting MCP client to {} (sse {})", baseUrl, sseEndpoint);
            HttpClientSseClientTransport transport = HttpClientSseClientTransport.builder(baseUrl)
                    .sseEndpoint(sseEndpoint)
                    .build();
            McpSyncClient c = McpClient.sync(transport)
                    .requestTimeout(Duration.ofSeconds(30))
                    .build();
            c.initialize();
            log.info("MCP client initialized. Tools: {}",
                    c.listTools().tools().stream().map(McpSchema.Tool::name).toList());
            client = c;
        }
        return client;
    }

    /**
     * Calls a tool and returns the first text content block parsed as JSON.
     */
    public JsonNode callTool(String name, Map<String, Object> args) {
        McpSchema.CallToolResult result = client().callTool(new McpSchema.CallToolRequest(name, args));
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("MCP tool '" + name + "' returned an error: " + textOf(result));
        }
        String text = textOf(result);
        try {
            return mapper.readTree(text == null || text.isBlank() ? "null" : text);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse MCP tool '" + name + "' result: " + text, e);
        }
    }

    private String textOf(McpSchema.CallToolResult result) {
        List<McpSchema.Content> content = result.content();
        if (content == null || content.isEmpty()) {
            return null;
        }
        for (McpSchema.Content c : content) {
            if (c instanceof McpSchema.TextContent tc) {
                return tc.text();
            }
        }
        return null;
    }

    @PreDestroy
    public void close() {
        if (client != null) {
            try {
                client.closeGracefully();
            } catch (Exception e) {
                log.warn("Error closing MCP client: {}", e.getMessage());
            }
        }
    }
}
