package com.example.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long> {
    List<ChatMessageEntity> findByGroupIdOrderByTimestampAsc(Long groupId);
    List<ChatMessageEntity> findByGroupId(Long groupId); // For deleting all messages by group ID
}