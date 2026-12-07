package com.example.agenteventas.services;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.MemoryAdvisor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AgentChatService {

    private static final Logger log = LoggerFactory.getLogger(AgentChatService.class);
    private static final String CONVERSATION_ID = "ventas-chat";

    // Usa el mismo cliente preparado con las reglas y herramientas del agente.
    private final ChatClient chatClient;

    public AgentChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    // Envía el mensaje y recibe la respuesta, conservando el hilo entre llamadas.
    public String chat(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("El mensaje no puede estar vacío.");
        }

        log.info("Mensaje de usuario enviado al modelo: {}", message);
        String response = chatClient.prompt()
                .user(message)
                .advisors(advisors -> advisors.param(MemoryAdvisor.CONVERSATION_ID, CONVERSATION_ID))
                .call()
                .content();
        log.info("Respuesta final del modelo: {}", response);
        return response;
    }
}
