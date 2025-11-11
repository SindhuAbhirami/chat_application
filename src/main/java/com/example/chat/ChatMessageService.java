package com.example.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; // For fallback system user
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ChatMessageService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SimpMessageSendingOperations messagingTemplate; // For sending system messages via WebSocket

    @Transactional
    public ChatMessageEntity saveChatMessage(Long groupId, Long senderId, String senderUsername, String content) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new RuntimeException("Sender user not found with ID: " + senderId));

        ChatMessageEntity message = new ChatMessageEntity();
        message.setGroupId(groupId);
        message.setSender(sender);
        message.setSenderUsername(senderUsername);
        message.setContent(content);
        message.setTimestamp(LocalDateTime.now());
        return chatMessageRepository.save(message);
    }

    @Transactional // Ensures user lookup/creation is part of the transaction
    public void sendSystemMessage(Long groupId, String content, Long userId) {
        User systemUser;
        Optional<User> existingSystemUser = userRepository.findByUsername("system");
        if (existingSystemUser.isPresent()) {
            systemUser = existingSystemUser.get();
        } else {
            // This fallback should ideally not be hit if CommandLineRunner works, but as a safeguard
            System.err.println(">>> WARNING: 'system' user not found during system message creation. Attempting to create fallback user.");
            systemUser = new User();
            systemUser.setName("System");
            systemUser.setPhoneNumber("0000000000");
            systemUser.setUsername("system");
            systemUser.setPasswordHash(new BCryptPasswordEncoder().encode("systempass")); // Hash a dummy password
            systemUser = userRepository.save(systemUser); // Save it to make it persistent
        }

        // Save the system message to history
        ChatMessageEntity systemMessage = new ChatMessageEntity();
        systemMessage.setGroupId(groupId);
        systemMessage.setSender(systemUser); // Assign the PERSISTED system user
        systemMessage.setSenderUsername("System");
        systemMessage.setContent(content);
        systemMessage.setTimestamp(LocalDateTime.now());
        chatMessageRepository.save(systemMessage);

        // Broadcast the system message via WebSocket
        ChatMessage messageDto = ChatMessage.builder()
                .groupId(groupId)
                .from("System")
                .text(content)
                .userId(systemUser.getId()) // Use the actual ID of the system user
                .type("SYSTEM") // Indicate this is a system message
                .build();
        messagingTemplate.convertAndSend("/topic/groups/" + groupId + "/messages", messageDto);
    }


    public List<ChatMessageDTO> getChatHistory(Long groupId) {
        return chatMessageRepository.findByGroupIdOrderByTimestampAsc(groupId)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private ChatMessageDTO convertToDto(ChatMessageEntity entity) {
        return new ChatMessageDTO(
                entity.getId(),
                entity.getSenderUsername(),
                entity.getSender().getId(),
                entity.getContent(),
                entity.getGroupId(),
                entity.getTimestamp(),
                // Determine type based on sender for now, or add a type field to ChatMessageEntity
                entity.getSenderUsername().equals("System") ? "SYSTEM" : "CHAT"
        );
    }
}