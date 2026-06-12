package com.example.eventmanagement.mcp;

import java.io.File;

import org.apache.catalina.Context;
import org.apache.catalina.Wrapper;
import org.apache.catalina.connector.Connector;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.descriptor.web.FilterDef;
import org.apache.tomcat.util.descriptor.web.FilterMap;

import com.example.eventmanagement.config.JacksonObjectMapperProvider;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;

public final class EventManagementMcpHttpServer implements AutoCloseable {

    static final String MCP_ENDPOINT = "/mcp";
    private static final int DEFAULT_PORT = 8090;
    private static final String DEFAULT_BIND_ADDRESS = "127.0.0.1";
    private static final String LOOPBACK_IPV6 = "::1";

    private final Tomcat tomcat;
    private final McpSyncServer mcpServer;
    private final HttpServletStreamableServerTransportProvider transport;

    private EventManagementMcpHttpServer(Tomcat tomcat, McpSyncServer mcpServer,
                                         HttpServletStreamableServerTransportProvider transport) {
        this.tomcat = tomcat;
        this.mcpServer = mcpServer;
        this.transport = transport;
    }

    public static void main(String[] args) throws Exception {
        int port = integerSetting("MCP_HTTP_PORT", "event.mcp.http.port", DEFAULT_PORT);
        String bindAddress = setting("MCP_HTTP_HOST", "event.mcp.http.host", DEFAULT_BIND_ADDRESS);
        String bearerToken = setting("MCP_HTTP_BEARER_TOKEN", "event.mcp.http.bearerToken", null);
        boolean allowInsecureRemote = booleanSetting(
                "MCP_HTTP_ALLOW_INSECURE_REMOTE",
                "event.mcp.http.allowInsecureRemote",
                false
        );

        validateRemoteSecurity(bindAddress, bearerToken, allowInsecureRemote);
        EventManagementMcpHttpServer server = start(bindAddress, port, bearerToken);
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));

        System.out.printf("Event Management MCP HTTP server listening on http://%s:%d%s%n",
                bindAddress, server.port(), MCP_ENDPOINT);
        System.out.printf("Bearer token authentication: %s%n", bearerToken == null ? "disabled" : "enabled");
        server.await();
    }

    static EventManagementMcpHttpServer start(String bindAddress, int port) throws Exception {
        return start(bindAddress, port, null);
    }

    static EventManagementMcpHttpServer start(String bindAddress, int port, String bearerToken) throws Exception {
        ObjectMapper objectMapper = new JacksonObjectMapperProvider()
                .getContext(Object.class)
                .copy()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        JacksonMcpJsonMapper jsonMapper = new JacksonMcpJsonMapper(objectMapper);
        HttpServletStreamableServerTransportProvider transport =
                HttpServletStreamableServerTransportProvider.builder()
                        .jsonMapper(jsonMapper)
                        .mcpEndpoint(MCP_ENDPOINT)
                        .build();
        EventManagementMcpFeatures features = new EventManagementMcpFeatures(objectMapper);

        McpSyncServer mcpServer = McpServer.sync(transport)
                .jsonMapper(jsonMapper)
                .serverInfo("event-management-mcp", "1.0.0")
                .instructions("Manage event categories, events, participants, registrations, check-in, and reports.")
                .capabilities(ServerCapabilities.builder()
                        .tools(false)
                        .resources(false, false)
                        .build())
                .immediateExecution(true)
                .validateToolInputs(true)
                .tools(features.tools())
                .resources(features.resources())
                .resourceTemplates(features.resourceTemplates())
                .build();

        Tomcat tomcat = new Tomcat();
        tomcat.setBaseDir(new File(System.getProperty("java.io.tmpdir"), "event-management-mcp-http").getPath());
        tomcat.setPort(port);

        Connector connector = tomcat.getConnector();
        connector.setProperty("address", bindAddress);

        Context context = tomcat.addContext("", new File(".").getAbsolutePath());
        Wrapper servlet = Tomcat.addServlet(context, "mcp", transport);
        servlet.setAsyncSupported(true);
        context.addServletMappingDecoded(MCP_ENDPOINT, "mcp");
        configureSecurityFilters(context, bearerToken);

        try {
            tomcat.start();
            return new EventManagementMcpHttpServer(tomcat, mcpServer, transport);
        } catch (Exception e) {
            mcpServer.closeGracefully();
            transport.closeGracefully().block();
            throw e;
        }
    }

    int port() {
        return tomcat.getConnector().getLocalPort();
    }

    void await() {
        tomcat.getServer().await();
    }

    @Override
    public void close() {
        try {
            mcpServer.closeGracefully();
            transport.closeGracefully().block();
            tomcat.stop();
            tomcat.destroy();
        } catch (Exception e) {
            throw new IllegalStateException("Could not stop MCP HTTP server", e);
        }
    }

    private static int integerSetting(String environmentName, String propertyName, int defaultValue) {
        String value = setting(environmentName, propertyName, String.valueOf(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(propertyName + " must be an integer", e);
        }
    }

    private static boolean booleanSetting(String environmentName, String propertyName, boolean defaultValue) {
        String value = setting(environmentName, propertyName, String.valueOf(defaultValue));
        return Boolean.parseBoolean(value);
    }

    private static String setting(String environmentName, String propertyName, String defaultValue) {
        String propertyValue = System.getProperty(propertyName);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue;
        }
        String environmentValue = System.getenv(environmentName);
        return environmentValue == null || environmentValue.isBlank() ? defaultValue : environmentValue;
    }

    static void validateRemoteSecurity(String bindAddress, String bearerToken, boolean allowInsecureRemote) {
        boolean loopback = DEFAULT_BIND_ADDRESS.equals(bindAddress)
                || "localhost".equalsIgnoreCase(bindAddress)
                || LOOPBACK_IPV6.equals(bindAddress);

        if (!loopback && bearerToken == null && !allowInsecureRemote) {
            throw new IllegalStateException(
                    "Refusing to bind MCP HTTP outside localhost without MCP_HTTP_BEARER_TOKEN. "
                            + "Set MCP_HTTP_ALLOW_INSECURE_REMOTE=true only for temporary test-data demos."
            );
        }
    }

    private static void configureSecurityFilters(Context context, String bearerToken) {
        addFilter(context, "mcpOrigin", new McpOriginFilter());

        if (bearerToken == null) {
            return;
        }

        addFilter(context, "mcpBearerToken", new McpBearerTokenFilter(bearerToken));
    }

    private static void addFilter(Context context, String name, jakarta.servlet.Filter filter) {
        FilterDef filterDefinition = new FilterDef();
        filterDefinition.setFilterName(name);
        filterDefinition.setFilter(filter);
        context.addFilterDef(filterDefinition);

        FilterMap filterMapping = new FilterMap();
        filterMapping.setFilterName(name);
        filterMapping.addURLPattern(MCP_ENDPOINT);
        context.addFilterMap(filterMapping);
    }
}
