package com.example.chat;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GroupMembershipRepository extends JpaRepository<GroupMembership, Long> {
    List<GroupMembership> findByUser(User user); // All memberships (active/inactive) for a user
    List<GroupMembership> findByUserAndActiveTrue(User user); // Active memberships for a user
    List<GroupMembership> findByUserAndActiveFalse(User user); // Inactive (past) memberships for a user

    Optional<GroupMembership> findByUserAndGroupAndActiveTrue(User user, ChatGroup group); // Active membership in specific group
    Optional<GroupMembership> findByUserAndGroup(User user, ChatGroup group); // Any membership in specific group

    List<GroupMembership> findByGroup(ChatGroup group); // All members (active/inactive) of a group
    List<GroupMembership> findByGroupAndActiveTrue(ChatGroup group); // Only active members of a group

    Optional<GroupMembership> findByUser_IdAndGroup_Id(Long userId, Long groupId); // Find any membership by IDs
}