package krikbuzz_live.ball;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "balls",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"match_id", "seq"}))
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    private long seq;
    private int innings;
    private int overNumber;
    private int ballNumber;
    private int batsmanRuns;
    private int extraRuns;
    private int totalRuns;
    private String extraType;
    private boolean wicket;
    private boolean legalDelivery;
}