package com.dressup.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "uploaded_images")
public class UploadedImage extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "original_url", nullable = false, length = 1024)
    private String originalUrl;

    @Column(name = "processed_url", length = 1024)
    private String processedUrl;

    @Column(name = "storage_provider", nullable = false, length = 32)
    private String storageProvider = "LOCAL";

    @Column(name = "cloudinary_public_id", length = 255)
    private String cloudinaryPublicId;

    @Column(name = "processed_public_id", length = 255)
    private String processedPublicId;

    @Column(name = "background_removed", nullable = false)
    private boolean backgroundRemoved = false;

    @Column(name = "background_removal_status", nullable = false, length = 32)
    private String backgroundRemovalStatus = "PENDING";

    @Column(name = "background_removal_message", length = 500)
    private String backgroundRemovalMessage;

    @Column(name = "mime_type", nullable = false, length = 100)
    private String mimeType;

    @Column(name = "file_size_bytes", nullable = false)
    private long fileSizeBytes;

    private Integer width;
    private Integer height;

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

    public String getOriginalUrl() {
        return originalUrl;
    }

    public void setOriginalUrl(String originalUrl) {
        this.originalUrl = originalUrl;
    }

    public String getProcessedUrl() {
        return processedUrl;
    }

    public void setProcessedUrl(String processedUrl) {
        this.processedUrl = processedUrl;
    }

    public String getStorageProvider() {
        return storageProvider;
    }

    public void setStorageProvider(String storageProvider) {
        this.storageProvider = storageProvider;
    }

    public String getCloudinaryPublicId() {
        return cloudinaryPublicId;
    }

    public void setCloudinaryPublicId(String cloudinaryPublicId) {
        this.cloudinaryPublicId = cloudinaryPublicId;
    }

    public String getProcessedPublicId() {
        return processedPublicId;
    }

    public void setProcessedPublicId(String processedPublicId) {
        this.processedPublicId = processedPublicId;
    }

    public boolean isBackgroundRemoved() {
        return backgroundRemoved;
    }

    public void setBackgroundRemoved(boolean backgroundRemoved) {
        this.backgroundRemoved = backgroundRemoved;
    }

    public String getBackgroundRemovalStatus() {
        return backgroundRemovalStatus;
    }

    public void setBackgroundRemovalStatus(String backgroundRemovalStatus) {
        this.backgroundRemovalStatus = backgroundRemovalStatus;
    }

    public String getBackgroundRemovalMessage() {
        return backgroundRemovalMessage;
    }

    public void setBackgroundRemovalMessage(String backgroundRemovalMessage) {
        this.backgroundRemovalMessage = backgroundRemovalMessage;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }
}
