package de.niklasvoelker.beerpongstats.account.exception;

public class UserAlreadyExistsException extends RuntimeException {
    public UserAlreadyExistsException(String username) {
        super("Ein Benutzer mit dem Namen '" + username + "' existiert bereits.");
    }
}
