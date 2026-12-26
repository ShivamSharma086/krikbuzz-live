package krikbuzz_live.chat;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "chat_messages")
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String matchId;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String senderName;

    @Column(nullable = false, length = 500)
    private String text;

    private LocalDateTime createdAt = LocalDateTime.now();
}