package com.example.chat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder // Used for easily creating system messages
public class ChatMessage {
    private String from; // Username of sender
    private String text;
    private Long groupId;
    private Long userId; // Sender's ID for client-side display logic and reporting
    private String type; // "CHAT" or "SYSTEM" (e.g., user left/joined)
}