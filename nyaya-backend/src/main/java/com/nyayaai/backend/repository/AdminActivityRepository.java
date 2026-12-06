package com.nyayaai.backend.repository;

import com.nyayaai.backend.model.AdminActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminActivityRepository extends JpaRepository<AdminActivity, Long> {
    List<AdminActivity> findAllByOrderByCreatedAtDesc();
}
