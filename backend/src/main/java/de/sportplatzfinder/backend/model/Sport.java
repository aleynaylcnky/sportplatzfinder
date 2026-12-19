package de.sportplatzfinder.backend.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sportart")
public class Sport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sportart_id")
    private long id;

    @Column(name = "bezeichnung", nullable = false, unique = true, length = 100)
    private String name;

    public Sport() {

    }

    public Sport(String name) {
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return "Sport [id=" + id + ", name=" + name + "]";
    }

}
