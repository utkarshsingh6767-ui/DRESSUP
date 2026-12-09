package com.dressup.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "clothing_items")
public class ClothingItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ClothingCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_image_id")
    private UploadedImage uploadedImage;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 120)
    private String brand;

    @Column(name = "primary_colour", length = 64)
    private String primaryColour;

    @Column(name = "colours_json", columnDefinition = "TEXT")
    private String coloursJson;

    @Column(name = "seasons_json", columnDefinition = "TEXT")
    private String seasonsJson;

    @Column(name = "occasions_json", columnDefinition = "TEXT")
    private String occasionsJson;

    @Column(name = "tags_json", columnDefinition = "TEXT")
    private String tagsJson;

    @Column(name = "image_url", nullable = false, length = 1024)
    private String imageUrl;

    @Column(name = "original_image_url", nullable = false, length = 1024)
    private String originalImageUrl;

    @Column(name = "background_removed", nullable = false)
    private boolean backgroundRemoved = false;

    @Column(name = "ai_detected", nullable = false)
    private boolean aiDetected = false;

    @Column(columnDefinition = "TEXT")
    private String notes;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ClothingCategory getCategory() {
        return category;
    }

    public void setCategory(ClothingCategory category) {
        this.category = category;
    }

    public UploadedImage getUploadedImage() {
        return uploadedImage;
    }

    public void setUploadedImage(UploadedImage uploadedImage) {
        this.uploadedImage = uploadedImage;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getPrimaryColour() {
        return primaryColour;
    }

    public void setPrimaryColour(String primaryColour) {
        this.primaryColour = primaryColour;
    }

    public String getColoursJson() {
        return coloursJson;
    }

    public void setColoursJson(String coloursJson) {
        this.coloursJson = coloursJson;
    }

    public String getSeasonsJson() {
        return seasonsJson;
    }

    public void setSeasonsJson(String seasonsJson) {
        this.seasonsJson = seasonsJson;
    }

    public String getOccasionsJson() {
        return occasionsJson;
    }

    public void setOccasionsJson(String occasionsJson) {
        this.occasionsJson = occasionsJson;
    }

    public String getTagsJson() {
        return tagsJson;
    }

    public void setTagsJson(String tagsJson) {
        this.tagsJson = tagsJson;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getOriginalImageUrl() {
        return originalImageUrl;
    }

    public void setOriginalImageUrl(String originalImageUrl) {
        this.originalImageUrl = originalImageUrl;
    }

    public boolean isBackgroundRemoved() {
        return backgroundRemoved;
    }

    public void setBackgroundRemoved(boolean backgroundRemoved) {
        this.backgroundRemoved = backgroundRemoved;
    }

    public boolean isAiDetected() {
        return aiDetected;
    }

    public void setAiDetected(boolean aiDetected) {
        this.aiDetected = aiDetected;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
