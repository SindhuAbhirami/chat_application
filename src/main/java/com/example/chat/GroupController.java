package com.example.chat;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired
    private GroupService groupService;

    @Autowired
    private ChatMessageService chatMessageService;

    @PostMapping("/create")
    public ResponseEntity<?> createGroup(@RequestBody Map<String, String> payload) {
        String groupName = payload.get("name");
        Long creatorId = Long.parseLong(payload.get("creatorId"));
        try {
            ChatGroup newGroup = groupService.createGroup(groupName, creatorId);
            return new ResponseEntity<>(newGroup, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.CONFLICT);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping("/{groupId}/join")
    public ResponseEntity<?> joinGroup(@PathVariable Long groupId, @RequestBody Map<String, Long> payload) {
        Long userId = payload.get("userId");
        if (userId == null) {
            return new ResponseEntity<>("User ID is required.", HttpStatus.BAD_REQUEST);
        }
        try {
            GroupMembership membership = groupService.joinGroup(groupId, userId);
            return new ResponseEntity<>(membership, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.CONFLICT);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/{groupId}/leave")
    public ResponseEntity<?> leaveGroup(@PathVariable Long groupId, @RequestBody Map<String, Long> payload) {
        Long userId = payload.get("userId");
        if (userId == null) {
            return new ResponseEntity<>("User ID is required.", HttpStatus.BAD_REQUEST);
        }
        try {
            groupService.leaveGroup(groupId, userId);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (IllegalStateException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.FORBIDDEN); // Leader trying to leave
        } catch (RuntimeException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/{groupId}") // Endpoint for deleting a group (leader only)
    public ResponseEntity<?> deleteGroup(@PathVariable Long groupId, @RequestParam Long requestingUserId) {
        try {
            groupService.deleteGroup(groupId, requestingUserId);
            return new ResponseEntity<>("Group deleted successfully.", HttpStatus.NO_CONTENT);
        } catch (SecurityException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.FORBIDDEN); // Not the creator
        } catch (RuntimeException e) {
            return new ResponseEntity<>(e.getMessage(), HttpStatus.BAD_REQUEST); // Group not found, etc.
        }
    }

    @GetMapping("/all")
    public ResponseEntity<List<ChatGroup>> getAllGroups() {
        return new ResponseEntity<>(groupService.getAllGroups(), HttpStatus.OK);
    }

    @GetMapping("/user/{userId}/active") // Get only active groups for a user
    public ResponseEntity<List<ChatGroup>> getActiveGroupsForUser(@PathVariable Long userId) {
        try {
            List<ChatGroup> groups = groupService.getActiveGroupsForUser(userId);
            return new ResponseEntity<>(groups, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/user/{userId}/past") // Get past (inactive) groups for a user
    public ResponseEntity<List<ChatGroup>> getPastGroupsForUser(@PathVariable Long userId) {
        try {
            List<ChatGroup> groups = groupService.getPastGroupsForUser(userId);
            return new ResponseEntity<>(groups, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

    @GetMapping("/{groupId}/details")
    public ResponseEntity<Map<String, Object>> getGroupDetails(@PathVariable Long groupId, @RequestParam Long userId) {
        Optional<ChatGroup> optionalGroup = groupService.getGroupById(groupId);

        if (optionalGroup.isEmpty()) {
            return new ResponseEntity<>(Collections.emptyMap(), HttpStatus.NOT_FOUND);
        }

        ChatGroup group = optionalGroup.get();

        // Authorization: user must have *some* membership (active or inactive) to see details
        Optional<GroupMembership> anyMembership = groupService.getAnyMembership(userId, groupId);

        if (anyMembership.isEmpty()) {
            return new ResponseEntity<>(Map.of("message", "You are not a member of this group."), HttpStatus.FORBIDDEN);
        }

        List<Map<String, Object>> members = group.getMemberships().stream()
                .map(m -> { // Use 'm' for membership object
                    Map<String, Object> memberMap = new HashMap<>();
                    memberMap.put("userId", m.getUser().getId());
                    memberMap.put("username", m.getUser().getUsername());
                    memberMap.put("name", m.getUser().getName());
                    memberMap.put("role", m.getRole().name());
                    memberMap.put("active", m.isActive()); // Include active status
                    return memberMap;
                })
                .collect(Collectors.toList());

        Map<String, Object> details = new HashMap<>();
        details.put("id", group.getId());
        details.put("name", group.getName());
        details.put("creatorId", group.getCreator().getId());
        details.put("creatorUsername", group.getCreator().getUsername());
        details.put("creatorName", group.getCreator().getName());
        details.put("members", members);

        return new ResponseEntity<>(details, HttpStatus.OK);
    }

    @GetMapping("/{groupId}/history")
    public ResponseEntity<List<ChatMessageDTO>> getChatHistory(@PathVariable Long groupId, @RequestParam Long userId) {
        // Authorization: only members (active or past) can view chat history
        if (groupService.getAnyMembership(userId, groupId).isEmpty()) { // Check for ANY membership
            return new ResponseEntity<>(Collections.emptyList(), HttpStatus.FORBIDDEN);
        }
        List<ChatMessageDTO> history = chatMessageService.getChatHistory(groupId);
        return new ResponseEntity<>(history, HttpStatus.OK);
    }

    @PostMapping("/report-message")
    public ResponseEntity<String> reportMessage(@RequestBody Map<String, Object> payload) {
        Long reporterId = Long.parseLong(payload.get("reporterId").toString());
        Long groupId = Long.parseLong(payload.get("groupId").toString());
        String messageContent = (String) payload.get("messageContent");
        groupService.reportMessage(reporterId, groupId, messageContent);
        return new ResponseEntity<>("Message reported successfully.", HttpStatus.OK);
    }

    @PostMapping("/report-user")
    public ResponseEntity<String> reportUser(@RequestBody Map<String, Object> payload) {
        Long reporterId = Long.parseLong(payload.get("reporterId").toString());
        Long reportedUserId = Long.parseLong(payload.get("reportedUserId").toString());
        Long groupId = Long.parseLong(payload.get("groupId").toString());
        String reason = (String) payload.get("reason");
        groupService.reportUser(reporterId, reportedUserId, groupId, reason);
        return new ResponseEntity<>("User reported successfully.", HttpStatus.OK);
    }
}