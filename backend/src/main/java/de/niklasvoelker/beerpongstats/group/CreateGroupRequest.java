package de.niklasvoelker.beerpongstats.group;

// displayName ist optional, ohne ihn heißt der Ersteller in der Gruppe wie sein Benutzername
record CreateGroupRequest(String name, String displayName) {
}
