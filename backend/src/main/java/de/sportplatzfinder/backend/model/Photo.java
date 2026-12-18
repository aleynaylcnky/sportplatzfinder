package de.sportplatzfinder.backend.model;


import jakarta.persistence.*;

@Entity
@Table(name = "foto")
public class Photo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "foto_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sportplatz_id", nullable = false)
    private SportFacility sportFacility;

    // bewusst ohne @Lob, sonst mappt Hibernate bei PostgreSQL auf "oid" statt "bytea"
    @Column(name = "bild", nullable = false, columnDefinition = "bytea")
    private byte[] image;

    public Photo() {

    }

    public Photo(SportFacility sportFacility, byte[] image) {
        this.sportFacility = sportFacility;
        this.image = image;
    }

    public long getId() {
        return id;
    }

    public SportFacility getSportFacility() {
        return sportFacility;
    }

    public void setSportFacility(SportFacility sportFacility) {
        this.sportFacility = sportFacility;
    }

    public byte[] getImage() {
        return image;
    }

    public void setImage(byte[] image) {
        this.image = image;
    }

    @Override
    public String toString() {
        return "Photo [id=" + id + ", imageSize=" + (image != null ? image.length : 0) + " Bytes]";
    }

}
