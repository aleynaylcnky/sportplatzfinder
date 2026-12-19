package de.sportplatzfinder.backend.model;

import java.time.LocalDateTime;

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
    private SportsFacility sportsFacility;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private AppUser uploadedBy;

    // Intentionally without @Lob, otherwise Hibernate maps to "oid" instead of "bytea" on PostgreSQL
    @Column(name = "bild", nullable = false, columnDefinition = "bytea")
    private byte[] image;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Column(name = "erstellt_am", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Photo() {

    }

    public Photo(SportsFacility sportsFacility, AppUser uploadedBy, byte[] image, String contentType) {
        this.sportsFacility = sportsFacility;
        this.uploadedBy = uploadedBy;
        this.image = image;
        this.contentType = contentType;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public long getId() {
        return id;
    }

    public SportsFacility getSportsFacility() {
        return sportsFacility;
    }

    public void setSportsFacility(SportsFacility sportsFacility) {
        this.sportsFacility = sportsFacility;
    }

    public AppUser getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(AppUser uploadedBy) {
        this.uploadedBy = uploadedBy;
    }

    public byte[] getImage() {
        return image;
    }

    public void setImage(byte[] image) {
        this.image = image;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Photo [id=" + id + ", contentType=" + contentType
                + ", imageSize=" + (image != null ? image.length : 0) + " bytes, createdAt=" + createdAt + "]";
    }

}
