package de.niklasvoelker.beerpongstats.invitation;

import de.niklasvoelker.beerpongstats.invitation.InvitationService.Preview;

public record InvitationPreviewResponse(String groupName, long memberCount) {
    public static InvitationPreviewResponse from(Preview preview) {
        return new InvitationPreviewResponse(preview.groupName(), preview.memberCount());
    }
}
