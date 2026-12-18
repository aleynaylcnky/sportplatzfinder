package de.sportplatzfinder.backend.model;
import jakarta.persistence.*;

@Entity
@Table(name = "sportart")
public class SportType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sportart_id")
    private long id;

    @Column(name = "bezeichnung", nullable = false, unique = true, length = 100)
    private String name;

    public SportType() {

    }

    public SportType(String name) {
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
        return "SportType [id=" + id + ", name=" + name + "]";
    }

}
