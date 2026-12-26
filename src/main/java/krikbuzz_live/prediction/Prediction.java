package krikbuzz_live.prediction;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(
        name = "predictions",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {
                        "user_id",
                        "match_id",
                        "innings",
                        "over_number"
                }
        )
)
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(nullable = false)
    private int innings;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(nullable = false)
    private String bucket;

    private int points = 0;

    private boolean settled = false;

    private LocalDateTime createdAt = LocalDateTime.now();
}