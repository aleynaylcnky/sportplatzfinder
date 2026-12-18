package de.sportplatzfinder.backend.model;


import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

import org.locationtech.jts.geom.Point;

@Entity
@Table(name = "sportplatz")
public class SportFacility {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sportplatz_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User user;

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
    private Integer numberOfHoops;

    @Column(name = "anzahl_tore")
    private Integer numberOfGoals;

    @Column(name = "anzahl_spielfelder")
    private Integer numberOfPitches;

    @Column(name = "kostenlos")
    private Boolean freeOfCharge;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private Status status = Status.PENDING;

    // n:m zu Sportart, Zwischentabelle sportplatz_sportart (zusammengesetzter PK)
    @ManyToMany
    @JoinTable(
        name = "sportplatz_sportart",
        joinColumns = @JoinColumn(name = "sportplatz_id"),
        inverseJoinColumns = @JoinColumn(name = "sportart_id")
    )
    private Set<SportType> sportTypes = new HashSet<>();

    public SportFacility() {

    }

    public SportFacility(User user, String name, String description, Point location,
                         String surface, Boolean lighting, Integer numberOfHoops, Integer numberOfGoals,
                         Integer numberOfPitches, Boolean freeOfCharge) {
        this.user = user;
        this.name = name;
        this.description = description;
        this.location = location;
        this.surface = surface;
        this.lighting = lighting;
        this.numberOfHoops = numberOfHoops;
        this.numberOfGoals = numberOfGoals;
        this.numberOfPitches = numberOfPitches;
        this.freeOfCharge = freeOfCharge;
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

    public Integer getNumberOfHoops() {
        return numberOfHoops;
    }

    public void setNumberOfHoops(Integer numberOfHoops) {
        this.numberOfHoops = numberOfHoops;
    }

    public Integer getNumberOfGoals() {
        return numberOfGoals;
    }

    public void setNumberOfGoals(Integer numberOfGoals) {
        this.numberOfGoals = numberOfGoals;
    }
    
    public Integer getNumberOfPitches() {
        return numberOfPitches;
    }

    public void setNumberOfPitches(Integer numberOfPitches) {
        this.numberOfPitches = numberOfPitches;
    }

    public Boolean getFreeOfCharge() {
        return freeOfCharge;
    }

    public void setFreeOfCharge(Boolean freeOfCharge) {
        this.freeOfCharge = freeOfCharge;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Set<SportType> getSportTypes() {
        return sportTypes;
    }

    public void setSportTypes(Set<SportType> sportTypes) {
        this.sportTypes = sportTypes;
    }

    @Override
    public String toString() {
        return "SportFacility [id=" + id + ", name=" + name + ", surface=" + surface
                + ", lighting=" + lighting + ", numberOfHoops=" + numberOfHoops
                + ", freeOfCharge=" + freeOfCharge + ", status=" + status + "]";
    }

}
