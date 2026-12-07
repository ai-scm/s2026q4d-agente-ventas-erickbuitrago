package com.example.agenteventas;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = {
        "spring.ai.model.chat=google-genai",
        "spring.ai.google.genai.api-key=test-api-key",
        "spring.ai.google.genai.chat.model=gemini-test",
        "spring.ai.mcp.client.enabled=false",
        "app.datasource.host=localhost",
        "app.datasource.port=5432",
        "app.datasource.name=test",
        "app.datasource.readonly-username=test",
        "app.datasource.readonly-password=test",
        "app.datasource.url=jdbc:postgresql://localhost:5432/test",
        "spring.ai.mcp.client.stdio.connections.postgres.args[2]=jdbc:postgresql://localhost:5432/test"
})
@Import(AgenteVentasApplicationTests.TestMcpConfiguration.class)
class AgenteVentasApplicationTests {

    @Test
    void contextLoads() {
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestMcpConfiguration {

        @Bean
        ToolCallbackProvider testMcpToolCallbackProvider() {
            return ToolCallbackProvider.from();
        }
    }
}
