package com.example.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class GroupService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ChatGroupRepository chatGroupRepository;

    @Autowired
    private GroupMembershipRepository groupMembershipRepository;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private ChatMessageService chatMessageService; // For sending system messages

    @Transactional
    public ChatGroup createGroup(String groupName, Long creatorId) {
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new RuntimeException("Creator user not found with ID: " + creatorId));

        if (chatGroupRepository.findByName(groupName).isPresent()) {
             throw new IllegalArgumentException("Group with name '" + groupName + "' already exists.");
        }

        ChatGroup group = new ChatGroup();
        group.setName(groupName);
        group.setCreator(creator);
        ChatGroup savedGroup = chatGroupRepository.save(group);

        // Add creator as LEADER (must be active)
        GroupMembership membership = new GroupMembership(null, creator, savedGroup, GroupMembership.Role.LEADER, true);
        groupMembershipRepository.save(membership);

        chatMessageService.sendSystemMessage(savedGroup.getId(), creator.getUsername() + " created the group.", creatorId);

        return savedGroup;
    }

    @Transactional
    public GroupMembership joinGroup(Long groupId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        ChatGroup group = chatGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found with ID: " + groupId));

        // Check if user is already an ACTIVE member
        if (groupMembershipRepository.findByUserAndGroupAndActiveTrue(user, group).isPresent()) {
            throw new IllegalArgumentException("User is already an active member of this group.");
        }

        // If they were a past member, reactivate their membership
        Optional<GroupMembership> inactiveMembership = groupMembershipRepository.findByUserAndGroup(user, group);
        if (inactiveMembership.isPresent()) {
            GroupMembership existingMembership = inactiveMembership.get();
            existingMembership.setActive(true);
            groupMembershipRepository.save(existingMembership);
            chatMessageService.sendSystemMessage(groupId, user.getUsername() + " has rejoined the group.", userId);
            return existingMembership;
        }


        // Otherwise, create a new active membership
        GroupMembership membership = new GroupMembership(null, user, group, GroupMembership.Role.MEMBER, true); // Always true for new joins
        GroupMembership newMembership = groupMembershipRepository.save(membership);
        chatMessageService.sendSystemMessage(groupId, user.getUsername() + " has joined the group.", userId);
        return newMembership;
    }

    @Transactional
    public void leaveGroup(Long groupId, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        ChatGroup group = chatGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found with ID: " + groupId));

        // Find only active membership for leaving
        GroupMembership membership = groupMembershipRepository.findByUserAndGroupAndActiveTrue(user, group)
                .orElseThrow(() -> new RuntimeException("User is not an active member of this group."));

        // Special logic for LEADER
        if (membership.getRole() == GroupMembership.Role.LEADER) {
            long activeOtherMembersCount = groupMembershipRepository.findByGroupAndActiveTrue(group).stream()
                                            .filter(m -> !m.getUser().getId().equals(userId))
                                            .count();
            if (activeOtherMembersCount > 0) {
                throw new IllegalStateException("Group leader cannot leave a group with other active members. Please transfer leadership or disband the group.");
            } else {
                // If leader is the only active one left, delete the group and all its associated data
                chatMessageService.sendSystemMessage(group.getId(), user.getUsername() + " has disbanded the group.", user.getId()); // Notify before deletion
                deleteGroupAndRelatedData(group);
                return;
            }
        }

        // For regular members (and leaders who are the last active member), soft-delete membership
        membership.setActive(false); // SOFT DELETE: Mark as inactive
        groupMembershipRepository.save(membership);
        chatMessageService.sendSystemMessage(group.getId(), user.getUsername() + " has left the group.", user.getId()); // Send system message
    }

    @Transactional // Method for creator to permanently delete a group
    public void deleteGroup(Long groupId, Long requestingUserId) {
        ChatGroup group = chatGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found with ID: " + groupId));

        // Authorization: Only the creator of the group can delete it
        if (!group.getCreator().getId().equals(requestingUserId)) {
            throw new SecurityException("Only the group creator can delete this group.");
        }

        // Send a system message before deleting everything (this message will be lost from history)
        chatMessageService.sendSystemMessage(group.getId(), "The group '" + group.getName() + "' has been disbanded by its creator.", requestingUserId);

        deleteGroupAndRelatedData(group);
    }

    @Transactional // Helper method for deletion logic for ALL related data
    private void deleteGroupAndRelatedData(ChatGroup group) {
        // Delete all chat messages for this group
        chatMessageRepository.deleteAll(chatMessageRepository.findByGroupId(group.getId()));

        // Delete all memberships for this group (active and inactive)
        groupMembershipRepository.deleteAll(groupMembershipRepository.findByGroup(group));

        // Finally, delete the group itself
        chatGroupRepository.delete(group);
    }

    public List<ChatGroup> getAllGroups() {
        return chatGroupRepository.findAll();
    }

    public List<ChatGroup> getActiveGroupsForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        return groupMembershipRepository.findByUserAndActiveTrue(user)
                .stream()
                .map(GroupMembership::getGroup)
                .collect(Collectors.toList());
    }

    public List<ChatGroup> getPastGroupsForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        return groupMembershipRepository.findByUserAndActiveFalse(user)
                .stream()
                .map(GroupMembership::getGroup)
                .collect(Collectors.toList());
    }

    public Optional<ChatGroup> getGroupById(Long groupId) {
        return chatGroupRepository.findById(groupId);
    }

    // Get an ACTIVE membership for a user in a group
    public Optional<GroupMembership> getMembership(Long userId, Long groupId) {
        Optional<User> userOpt = userRepository.findById(userId);
        Optional<ChatGroup> groupOpt = chatGroupRepository.findById(groupId);

        if (userOpt.isEmpty() || groupOpt.isEmpty()) {
            return Optional.empty();
        }
        return groupMembershipRepository.findByUserAndGroupAndActiveTrue(userOpt.get(), groupOpt.get());
    }

    // Get ANY membership for a user in a group (active or inactive)
    public Optional<GroupMembership> getAnyMembership(Long userId, Long groupId) {
        Optional<User> userOpt = userRepository.findById(userId);
        Optional<ChatGroup> groupOpt = chatGroupRepository.findById(groupId);

        if (userOpt.isEmpty() || groupOpt.isEmpty()) {
            return Optional.empty();
        }
        return groupMembershipRepository.findByUserAndGroup(userOpt.get(), groupOpt.get());
    }

    // --- Reporting --- (No changes)
    public void reportMessage(Long reporterId, Long groupId, String messageContent) { /* ... */ }
    public void reportUser(Long reporterId, Long reportedUserId, Long groupId, String reason) { /* ... */ }
}