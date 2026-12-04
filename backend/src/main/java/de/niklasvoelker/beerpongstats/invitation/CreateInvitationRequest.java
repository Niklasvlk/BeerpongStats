package de.niklasvoelker.beerpongstats.invitation;

// Beide Werte sind optional: ohne Angabe gilt die Einladung 7 Tage und ohne Nutzungslimit
record CreateInvitationRequest(Integer expiresInDays, Integer maxUses) {
}
