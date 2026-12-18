package de.sportplatzfinder.backend.model;



import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bewertung")
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bewertung_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sportplatz_id", nullable = false)
    private SportFacility sportFacility;

    @Column(name = "sterne", nullable = false)
    private Integer stars;

    @Column(name = "text", columnDefinition = "TEXT")
    private String text;

    @Column(name = "erstellt_am", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Rating() {

    }

    public Rating(User user, SportFacility sportFacility, Integer stars, String text) {
        this.user = user;
        this.sportFacility = sportFacility;
        this.stars = stars;
        this.text = text;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public SportFacility getSportFacility() {
        return sportFacility;
    }

    public void setSportFacility(SportFacility sportFacility) {
        this.sportFacility = sportFacility;
    }

    public Integer getStars() {
        return stars;
    }

    public void setStars(Integer stars) {
        this.stars = stars;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Rating [id=" + id + ", stars=" + stars + ", text=" + text + ", createdAt=" + createdAt + "]";
    }

}
