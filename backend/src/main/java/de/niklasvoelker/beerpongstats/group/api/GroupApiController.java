package de.niklasvoelker.beerpongstats.group.api;

import de.niklasvoelker.beerpongstats.account.security.AppUserDetails;
import de.niklasvoelker.beerpongstats.group.api.dto.CreateGroupRequest;
import de.niklasvoelker.beerpongstats.group.api.dto.GroupResponse;
import de.niklasvoelker.beerpongstats.group.api.dto.RenameGroupRequest;
import de.niklasvoelker.beerpongstats.group.service.GroupService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupApiController {

    private final GroupService groupService;

    public GroupApiController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<GroupResponse> myGroups(@AuthenticationPrincipal AppUserDetails user) {
        return groupService.getMyGroups(user.getId()).stream().map(GroupResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@RequestBody CreateGroupRequest request,
                                                     @AuthenticationPrincipal AppUserDetails user) {
        GroupResponse group = GroupResponse.from(
                groupService.createGroup(user.getId(), request.name(), request.displayName()));
        return ResponseEntity.created(URI.create("/api/groups/" + group.id())).body(group);
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(@PathVariable Long groupId, @AuthenticationPrincipal AppUserDetails user) {
        return GroupResponse.from(groupService.getGroup(groupId, user.getId()));
    }

    // Nur Admins
    @PatchMapping("/{groupId}")
    public GroupResponse rename(@PathVariable Long groupId, @RequestBody RenameGroupRequest request,
                                @AuthenticationPrincipal AppUserDetails user) {
        return GroupResponse.from(groupService.renameGroup(groupId, user.getId(), request.name()));
    }

    // Nur Admins; löscht die Gruppe samt Matches, Spielern und Einladungen
    @DeleteMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId, @AuthenticationPrincipal AppUserDetails user) {
        groupService.deleteGroup(groupId, user.getId());
    }
}
