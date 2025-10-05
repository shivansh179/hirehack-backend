package com.hirehack.hirehack.repository;

import com.hirehack.hirehack.entity.PerformanceReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PerformanceReportRepository extends JpaRepository<PerformanceReport, String> {
    Optional<PerformanceReport> findByInterviewId(Long interviewId);
    boolean existsByInterviewId(Long interviewId);
}



