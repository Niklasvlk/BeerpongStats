package de.niklasvoelker.beerpongstats.match.model;

import de.niklasvoelker.beerpongstats.group.model.Player;
import de.niklasvoelker.beerpongstats.group.model.PongGroup;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private PongGroup group;

    // Gewinner-Team
    @ManyToOne
    @JoinColumn(name = "winner1_id", nullable = false)
    private Player winner1;

    @ManyToOne
    @JoinColumn(name = "winner2_id")
    private Player winner2; // optional

    // Verlierer-Team
    @ManyToOne
    @JoinColumn(name = "loser1_id", nullable = false)
    private Player loser1;

    @ManyToOne
    @JoinColumn(name = "loser2_id")
    private Player loser2; // optional

    // Optional: getroffene Becher pro Spieler
    private Integer winner1Cups; // nullable = optional
    private Integer winner2Cups;
    private Integer loser1Cups;
    private Integer loser2Cups;

    private LocalDateTime playedAt;
}