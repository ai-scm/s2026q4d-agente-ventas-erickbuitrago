package com.example.agenteventas;

import com.example.agenteventas.controllers.ChatController;
import com.example.agenteventas.controllers.ImageController;
import com.example.agenteventas.services.AgentChatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RestControllersTests {

    @TempDir
    Path outputDirectory;

    @Test
    void chatEndpointReturnsAgentReply() throws Exception {
        AgentChatService agentChatService = mock(AgentChatService.class);
        when(agentChatService.chat("Ventas de Bogotá")).thenReturn("Total: 1500000");
        MockMvc mockMvc = standaloneSetup(new ChatController(agentChatService)).build();

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Ventas de Bogotá\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Total: 1500000"));

        verify(agentChatService).chat("Ventas de Bogotá");
    }

    @Test
    void imageEndpointServesPngFromOutputDirectory() throws Exception {
        byte[] pngContent = new byte[]{(byte) 0x89, 'P', 'N', 'G'};
        Files.write(outputDirectory.resolve("chart.png"), pngContent);
        MockMvc mockMvc = standaloneSetup(new ImageController(outputDirectory.toString())).build();

        mockMvc.perform(get("/api/images/chart.png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(pngContent));
    }

    @Test
    void imageEndpointDoesNotAllowPathTraversal() throws Exception {
        MockMvc mockMvc = standaloneSetup(new ImageController(outputDirectory.toString())).build();

        mockMvc.perform(get("/api/images/..%2Fsecret.png"))
                .andExpect(status().isNotFound());
    }
}
