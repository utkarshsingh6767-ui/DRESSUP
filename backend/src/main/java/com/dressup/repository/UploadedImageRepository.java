package com.dressup.repository;

import com.dressup.entity.UploadedImage;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UploadedImageRepository extends JpaRepository<UploadedImage, Long> {
    Optional<UploadedImage> findByIdAndUserId(Long id, Long userId);
}
