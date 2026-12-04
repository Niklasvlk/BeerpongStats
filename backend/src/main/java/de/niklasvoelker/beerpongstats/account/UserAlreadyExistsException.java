package de.niklasvoelker.beerpongstats.account;

public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String username) {
        super("Ein Benutzer mit dem Namen '" + username + "' existiert bereits.");
    }
}
