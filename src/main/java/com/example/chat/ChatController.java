package com.example.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Controller;
import org.springframework.messaging.handler.annotation.Payload;

@Controller
public class ChatController {

    @Autowired
    private SimpMessageSendingOperations messagingTemplate;

    @Autowired
    private ChatMessageService chatMessageService; // Inject ChatMessageService

    // Handles regular chat messages
    @MessageMapping("/sendMessage")
    public void sendMessage(@Payload ChatMessage message) {
        System.out.println("Received CHAT message for Group " + message.getGroupId() + ": From " + message.getFrom() + " (User ID: " + message.getUserId() + ") - " + message.getText());

        if (message.getGroupId() != null && message.getUserId() != null) {
            // Set message type to CHAT
            message.setType("CHAT");
            // Save the message to the database
            chatMessageService.saveChatMessage(
                    message.getGroupId(),
                    message.getUserId(),
                    message.getFrom(),
                    message.getText()
            );

            // Now broadcast the message to all subscribers
            messagingTemplate.convertAndSend("/topic/groups/" + message.getGroupId() + "/messages", message);
        } else {
            System.err.println("Message received without a groupId or userId: " + message.getText());
        }
    }
}