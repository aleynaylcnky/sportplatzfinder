package de.sportplatzfinder.backend.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

import org.locationtech.jts.geom.Point;

@Entity
@Table(name = "sportplatz")
public class SportsFacility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sportplatz_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private AppUser user;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "beschreibung", columnDefinition = "TEXT")
    private String description;

    @Column(name = "standort", nullable = false, columnDefinition = "geography(Point,4326)")
    private Point location;

    @Column(name = "untergrund", length = 100)
    private String surface;

    @Column(name = "beleuchtung")
    private Boolean lighting;

    @Column(name = "anzahl_koerbe")
    private Integer hoopCount;

    @Column(name = "anzahl_tore")
    private Integer goalCount;

    @Column(name = "anzahl_spielfelder")
    private Integer pitchCount;

    @Column(name = "kostenlos")
    private Boolean isFree;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.PENDING;

    // n:m to Sport, join table sportplatz_sportart (composite PK)
    @ManyToMany
    @JoinTable(
        name = "sportplatz_sportart",
        joinColumns = @JoinColumn(name = "sportplatz_id"),
        inverseJoinColumns = @JoinColumn(name = "sportart_id")
    )
    private Set<Sport> sports = new HashSet<>();

    public SportsFacility() {

    }

    public SportsFacility(AppUser user, String name, String description, Point location,
                          String surface, Boolean lighting, Integer hoopCount, Integer goalCount,
                          Integer pitchCount, Boolean isFree) {
        this.user = user;
        this.name = name;
        this.description = description;
        this.location = location;
        this.surface = surface;
        this.lighting = lighting;
        this.hoopCount = hoopCount;
        this.goalCount = goalCount;
        this.pitchCount = pitchCount;
        this.isFree = isFree;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Point getLocation() {
        return location;
    }

    public void setLocation(Point location) {
        this.location = location;
    }

    public String getSurface() {
        return surface;
    }

    public void setSurface(String surface) {
        this.surface = surface;
    }

    public Boolean getLighting() {
        return lighting;
    }

    public void setLighting(Boolean lighting) {
        this.lighting = lighting;
    }

    public Integer getHoopCount() {
        return hoopCount;
    }

    public void setHoopCount(Integer hoopCount) {
        this.hoopCount = hoopCount;
    }

    public Integer getGoalCount() {
        return goalCount;
    }

    public void setGoalCount(Integer goalCount) {
        this.goalCount = goalCount;
    }

    public Integer getPitchCount() {
        return pitchCount;
    }

    public void setPitchCount(Integer pitchCount) {
        this.pitchCount = pitchCount;
    }

    public Boolean getIsFree() {
        return isFree;
    }

    public void setIsFree(Boolean isFree) {
        this.isFree = isFree;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Set<Sport> getSports() {
        return sports;
    }

    public void setSports(Set<Sport> sports) {
        this.sports = sports;
    }

    @Override
    public String toString() {
        return "SportsFacility [id=" + id + ", name=" + name + ", surface=" + surface
                + ", lighting=" + lighting + ", hoopCount=" + hoopCount
                + ", isFree=" + isFree + ", status=" + status + "]";
    }

}
