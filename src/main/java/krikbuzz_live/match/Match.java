package krikbuzz_live.match;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "matches")
public class Match {

    @Id
    private String id;

    private String team1;
    private String team2;
    private String status;
    private int currentInnings = 1;
    private int totalRuns = 0;
    private int wickets = 0;
    private int legalBalls = 0;
}