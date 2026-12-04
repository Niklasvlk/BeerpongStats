package de.niklasvoelker.beerpongstats.account.service;

/**
 * Ein Account wird gelöscht. Wird synchron in der Transaktion des Löschens verarbeitet, bevor der Account selbst
 * verschwindet: Wer noch Daten an ihm hängen hat, räumt sie jetzt auf oder bricht mit einer Exception alles ab.
 */
public record AccountDeletionRequested(Long userId) {
}
