package de.niklasvoelker.beerpongstats.account;

record UserResponse(Long id, String username) {
    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getUsername());
    }
}
