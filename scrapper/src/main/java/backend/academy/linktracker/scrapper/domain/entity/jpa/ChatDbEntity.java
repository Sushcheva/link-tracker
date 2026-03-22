package backend.academy.linktracker.scrapper.domain.entity.jpa;


import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "chats")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChatDbEntity {
    @Id
    @Column(name = "chat_id")
    private Long id;

    @Column(name = "registered_at")
    private OffsetDateTime registeredAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "subscriptions",
        joinColumns = @JoinColumn(name = "chat_id"),
        inverseJoinColumns = @JoinColumn(name = "link_id")
    )
    private Set<LinkDbEntity> links = new HashSet<>();
}
