package de.niklasvoelker.beerpongstats.group.exception;

public class NotGroupAdminException extends RuntimeException {

    public NotGroupAdminException() {
        super("Das dürfen nur Admins der Gruppe.");
    }
}
