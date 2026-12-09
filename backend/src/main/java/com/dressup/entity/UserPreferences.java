package com.dressup.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_preferences")
public class UserPreferences extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "preferred_styles", columnDefinition = "TEXT")
    private String preferredStyles;

    @Column(name = "favourite_colours", columnDefinition = "TEXT")
    private String favouriteColours;

    @Column(name = "default_weather_unit", nullable = false, length = 16)
    private String defaultWeatherUnit = "CELSIUS";

    @Column(name = "try_on_default_photo_url", length = 1024)
    private String tryOnDefaultPhotoUrl;

    @Column(name = "email_reminders", nullable = false)
    private boolean emailReminders = true;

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

    public String getPreferredStyles() {
        return preferredStyles;
    }

    public void setPreferredStyles(String preferredStyles) {
        this.preferredStyles = preferredStyles;
    }

    public String getFavouriteColours() {
        return favouriteColours;
    }

    public void setFavouriteColours(String favouriteColours) {
        this.favouriteColours = favouriteColours;
    }

    public String getDefaultWeatherUnit() {
        return defaultWeatherUnit;
    }

    public void setDefaultWeatherUnit(String defaultWeatherUnit) {
        this.defaultWeatherUnit = defaultWeatherUnit;
    }

    public String getTryOnDefaultPhotoUrl() {
        return tryOnDefaultPhotoUrl;
    }

    public void setTryOnDefaultPhotoUrl(String tryOnDefaultPhotoUrl) {
        this.tryOnDefaultPhotoUrl = tryOnDefaultPhotoUrl;
    }

    public boolean isEmailReminders() {
        return emailReminders;
    }

    public void setEmailReminders(boolean emailReminders) {
        this.emailReminders = emailReminders;
    }
}
