package de.niklasvoelker.beerpongstats.match.exception;

public class DuplicateMatchException extends RuntimeException {
    public DuplicateMatchException(String message) {
        super(message);
    }
}
