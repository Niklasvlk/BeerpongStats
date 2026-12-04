package de.niklasvoelker.beerpongstats.account;

public record UserResponse(Long id, String username) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername());
    }
}
