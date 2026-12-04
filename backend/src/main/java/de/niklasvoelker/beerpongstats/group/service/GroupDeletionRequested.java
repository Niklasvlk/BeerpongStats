package de.niklasvoelker.beerpongstats.group.service;

/**
 * Eine Gruppe wird gelöscht. Wird synchron in der Transaktion des Löschens verarbeitet, bevor Spieler und Gruppe
 * verschwinden: Wer Daten mit Fremdschlüssel darauf hat, löscht sie jetzt.
 */
public record GroupDeletionRequested(Long groupId) {
}
