package com.example.chat;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    @ManyToOne
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private Set<GroupMembership> memberships = new HashSet<>();

    // Helper method to check if a user is any kind of member (active or inactive)
    public boolean isMember(Long userId) {
        return memberships.stream().anyMatch(m -> m.getUser().getId().equals(userId));
    }

    // Helper method to check if a user is the creator (who is also leader by default)
    public boolean isCreator(Long userId) {
        return this.creator != null && this.creator.getId().equals(userId);
    }

    // Helper method to check if a user is specifically a leader in the group (active or inactive membership role)
    public boolean isLeader(Long userId) {
        return memberships.stream()
                .anyMatch(m -> m.getUser().getId().equals(userId) && m.getRole() == GroupMembership.Role.LEADER);
    }
}