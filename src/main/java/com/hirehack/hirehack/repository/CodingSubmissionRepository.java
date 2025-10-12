package com.hirehack.hirehack.repository;

import com.hirehack.hirehack.entity.CodingSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, UUID> {
    List<CodingSubmission> findByQuestionId(Long questionId);
    List<CodingSubmission> findByStatus(String status);
    Optional<CodingSubmission> findTopByQuestionIdOrderBySubmittedAtDesc(Long questionId);
}



