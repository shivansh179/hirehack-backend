package com.hirehack.hirehack.repository;

import com.hirehack.hirehack.entity.InterviewFocusArea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InterviewFocusAreaRepository extends JpaRepository<InterviewFocusArea, Long> {
    List<InterviewFocusArea> findByInterviewId(Long interviewId);
    void deleteByInterviewId(Long interviewId);
}



