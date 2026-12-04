package de.niklasvoelker.beerpongstats.group.service;

import de.niklasvoelker.beerpongstats.group.exception.GroupNotFoundException;
import de.niklasvoelker.beerpongstats.group.exception.NotGroupAdminException;
import de.niklasvoelker.beerpongstats.group.model.Player;
import de.niklasvoelker.beerpongstats.group.model.Role;
import de.niklasvoelker.beerpongstats.group.repository.PlayerRepository;
import org.springframework.stereotype.Component;

/**
 * Zentrale Prüfung, ob ein Benutzer Mitglied einer Gruppe ist. Wer nicht Mitglied ist, bekommt dieselbe Antwort wie
 * bei einer Gruppe, die es nicht gibt.
 */
@Component
public class GroupAccess {

    private final PlayerRepository playerRepository;

    public GroupAccess(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    public Player requireMember(Long groupId, Long userId) {
        return playerRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(GroupNotFoundException::new);
    }

    // Admin-Endpoints rufen das zusätzlich zur Mitgliedschaftsprüfung des Interceptors auf
    public Player requireAdmin(Long groupId, Long userId) {
        Player member = requireMember(groupId, userId);
        if (member.getRole() != Role.ADMIN) {
            throw new NotGroupAdminException();
        }
        return member;
    }
}
