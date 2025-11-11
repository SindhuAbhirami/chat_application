package com.example.chat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GroupMembership {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore // Ignore the full User object to prevent infinite recursion
    private User user;

    @ManyToOne 
    @JoinColumn(name = "group_id", nullable = false)
    @JsonIgnore // Ignore the full ChatGroup object to prevent infinite recursion
    private ChatGroup group;

    @Enumerated(EnumType.STRING)
    private Role role; // LEADER or MEMBER

    private boolean active = true; // Flag to mark if membership is active or historical

    public enum Role {
        LEADER, MEMBER
    }

    // Expose userId directly for JSON serialization without the full User object
    public Long getUserId() {
        return user != null ? user.getId() : null;
    }
}