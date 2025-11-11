package com.example.chat;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessageDTO {
    private Long id;
    private String from; // Sender's username
    private Long userId; // Sender's ID
    private String text; // Message content
    private Long groupId;
    private LocalDateTime timestamp;
    private String type; // "CHAT" or "SYSTEM"
}