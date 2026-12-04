package de.niklasvoelker.beerpongstats.group.api;

import de.niklasvoelker.beerpongstats.account.security.AppUserDetails;
import de.niklasvoelker.beerpongstats.group.api.dto.ChangeRoleRequest;
import de.niklasvoelker.beerpongstats.group.api.dto.MemberResponse;
import de.niklasvoelker.beerpongstats.group.service.GroupService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Der GroupAccessInterceptor lässt nur Mitglieder der Gruppe an diese Endpoints
@RestController
@RequestMapping("/api/groups/{groupId}/members")
public class MemberApiController {

    private final GroupService groupService;

    public MemberApiController(GroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public List<MemberResponse> members(@PathVariable Long groupId) {
        return groupService.getPlayers(groupId).stream().map(MemberResponse::from).toList();
    }

    // Nur Admins
    @PatchMapping("/{playerId}")
    public MemberResponse changeRole(@PathVariable Long groupId, @PathVariable Long playerId,
                                     @RequestBody ChangeRoleRequest request,
                                     @AuthenticationPrincipal AppUserDetails user) {
        return MemberResponse.from(groupService.changeRole(groupId, user.getId(), playerId, request.role()));
    }

    // Nur Admins
    @DeleteMapping("/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long groupId, @PathVariable Long playerId,
                       @AuthenticationPrincipal AppUserDetails user) {
        groupService.removeMember(groupId, user.getId(), playerId);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@PathVariable Long groupId, @AuthenticationPrincipal AppUserDetails user) {
        groupService.leaveGroup(groupId, user.getId());
    }
}
