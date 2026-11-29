package notkirill.workshopmanager.item.organization.tag;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_tags")
public class UserTag {
    @Id
    @NotNull
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private long id;

    @NotNull
    @Column(name = "user_id", nullable = false)
    private long userId;

    @NotNull
    @Column(name = "display_name", nullable = false)
    private String displayName;

    @NotNull
    @Column(name = "game_id", nullable = false)
    private long gameId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "color", columnDefinition = "tag_color", nullable = false)
    private TagColor color = TagColor.PURPLE;

    protected UserTag() {
        // Required by JPA
    }

    public UserTag(long userId, String displayName, long gameId) {
        this.userId = userId;
        this.displayName = displayName;
        this.gameId = gameId;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public long getGameId() {
        return gameId;
    }

    public void setGameId(long gameId) {
        this.gameId = gameId;
    }

    public TagColor getColor() {
        return color;
    }

    public void setColor(TagColor color) {
        this.color = color;
    }

    @Override
    public String toString() {
        return "UserTag{" +
                "id=" + id +
                ", userId=" + userId +
                ", displayName='" + displayName + '\'' +
                ", gameId=" + gameId +
                ", color=" + color +
                '}';
    }
}
