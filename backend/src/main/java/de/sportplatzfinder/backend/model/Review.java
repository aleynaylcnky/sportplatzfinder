package de.sportplatzfinder.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bewertung")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bewertung_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private AppUser user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sportplatz_id", nullable = false)
    private SportsFacility sportsFacility;

    @Column(name = "sterne", nullable = false)
    private Integer stars;

    @Column(name = "text", columnDefinition = "TEXT")
    private String text;

    @Column(name = "erstellt_am", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Review() {

    }

    public Review(AppUser user, SportsFacility sportsFacility, Integer stars, String text) {
        this.user = user;
        this.sportsFacility = sportsFacility;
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

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public SportsFacility getSportsFacility() {
        return sportsFacility;
    }

    public void setSportsFacility(SportsFacility sportsFacility) {
        this.sportsFacility = sportsFacility;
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
        return "Review [id=" + id + ", stars=" + stars + ", text=" + text + ", createdAt=" + createdAt + "]";
    }

}
