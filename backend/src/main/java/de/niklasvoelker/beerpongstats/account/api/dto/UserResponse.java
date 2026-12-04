package de.niklasvoelker.beerpongstats.account.api.dto;

import de.niklasvoelker.beerpongstats.account.model.AppUser;

public record UserResponse(Long id, String username) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername());
    }
}
