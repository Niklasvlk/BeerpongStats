package de.niklasvoelker.beerpongstats.devdata;

import de.niklasvoelker.beerpongstats.account.model.AppUser;
import de.niklasvoelker.beerpongstats.account.repository.AppUserRepository;
import de.niklasvoelker.beerpongstats.account.service.UserService;
import de.niklasvoelker.beerpongstats.group.service.GroupService;
import de.niklasvoelker.beerpongstats.invitation.service.InvitationService;
import de.niklasvoelker.beerpongstats.match.service.MatchDTO;
import de.niklasvoelker.beerpongstats.match.service.MatchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Füllt eine leere lokale Datenbank mit Testdaten: 8 Accounts, 2 Gruppen mit je 4 Mitgliedern, ein Match pro Gruppe.
 * <p>
 * Läuft nur mit dem Profil {@code dev}, damit Produktion nie Testaccounts mit bekanntem Passwort bekommt. Die Daten
 * entstehen über die echten Services statt per SQL, so stimmen Passwort-Hashes und Statistiken und bleiben es auch,
 * wenn sich die Fachlogik ändert. Gibt es schon einen Account, passiert nichts: Ein Neustart legt nichts doppelt an
 * und überschreibt keine Daten, die man von Hand angelegt hat.
 */
@Slf4j
@Component
@Profile("dev")
class DevDataSeeder implements ApplicationRunner {

    // Nur für die lokale Entwicklung, steht bewusst auch im README
    static final String PASSWORD = "beerpong123";

    private final AppUserRepository userRepository;
    private final UserService userService;
    private final GroupService groupService;
    private final InvitationService invitationService;
    private final MatchService matchService;

    DevDataSeeder(AppUserRepository userRepository, UserService userService, GroupService groupService,
                  InvitationService invitationService, MatchService matchService) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.groupService = groupService;
        this.invitationService = invitationService;
        this.matchService = matchService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Testdaten übersprungen: Die Datenbank enthält bereits Accounts.");
            return;
        }

        seedGroup("WG Kickers", List.of("anna", "ben", "clara", "david"),
                MatchDTO.builder()
                        .winner1("anna").winner1Cups(6)
                        .winner2("ben").winner2Cups(4)
                        .loser1("clara").loser1Cups(3)
                        .loser2("david").loser2Cups(1)
                        .build());

        seedGroup("Stammtisch", List.of("emma", "felix", "greta", "hannes"),
                MatchDTO.builder()
                        .winner1("emma").winner1Cups(5)
                        .winner2("greta").winner2Cups(5)
                        .loser1("felix").loser1Cups(2)
                        .loser2("hannes").loser2Cups(2)
                        .build());

        log.info("Testdaten angelegt: 8 Accounts (Passwort '{}'), 2 Gruppen, 2 Matches.", PASSWORD);
    }

    // Der erste Name gründet die Gruppe und ist Admin, die übrigen treten über eine Einladung bei
    private void seedGroup(String groupName, List<String> usernames, MatchDTO match) {
        List<AppUser> users = new ArrayList<>();
        for (String username : usernames) {
            users.add(userService.register(username, PASSWORD));
        }

        AppUser admin = users.getFirst();
        Long groupId = groupService.createGroup(admin.getId(), groupName, null).group().getId();

        String token = invitationService.createInvitation(groupId, admin.getId(), 1, users.size() - 1).token();
        for (AppUser member : users.subList(1, users.size())) {
            invitationService.accept(token, member.getId(), null);
        }

        matchService.createMatch(groupId, match);
    }
}
