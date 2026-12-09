package com.dressup.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "outfits")
public class Outfit extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(length = 100)
    private String occasion;

    @Column(length = 64)
    private String season;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "canvas_background", nullable = false, length = 64)
    private String canvasBackground = "#FFFDF9";

    @Column(name = "preview_image_url", length = 1024)
    private String previewImageUrl;

    @Column(name = "is_ai_generated", nullable = false)
    private boolean isAiGenerated = false;

    @OneToMany(mappedBy = "outfit", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("zIndex ASC")
    private List<OutfitItem> items = new ArrayList<>();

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCanvasBackground() {
        return canvasBackground;
    }

    public void setCanvasBackground(String canvasBackground) {
        this.canvasBackground = canvasBackground;
    }

    public String getPreviewImageUrl() {
        return previewImageUrl;
    }

    public void setPreviewImageUrl(String previewImageUrl) {
        this.previewImageUrl = previewImageUrl;
    }

    public boolean isAiGenerated() {
        return isAiGenerated;
    }

    public void setAiGenerated(boolean aiGenerated) {
        isAiGenerated = aiGenerated;
    }

    public List<OutfitItem> getItems() {
        return items;
    }

    public void setItems(List<OutfitItem> items) {
        this.items = items;
    }
}
