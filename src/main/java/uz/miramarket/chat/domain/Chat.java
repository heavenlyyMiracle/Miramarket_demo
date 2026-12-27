package uz.miramarket.chat.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import uz.miramarket.user.domain.User;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chats", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_chat_users",
                columnNames = {"first_user_id", "second_user_id"}
        )
})
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Chat {


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "first_user_id")
    private User firstUser;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "second_user_id")
    private User secondUser;


    @CreationTimestamp
    private Instant timestamp;



}
