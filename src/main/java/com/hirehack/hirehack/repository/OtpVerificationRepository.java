package com.hirehack.hirehack.repository;

import com.hirehack.hirehack.entity.OtpVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {
    
    @Query(value = "SELECT * FROM otp_verifications WHERE phone_number = :phoneNumber AND is_verified = false AND expires_at > :currentTime ORDER BY created_at DESC LIMIT 1", nativeQuery = true)
    Optional<OtpVerification> findLatestUnverifiedOtpByPhoneNumber(@Param("phoneNumber") String phoneNumber, @Param("currentTime") OffsetDateTime currentTime);
    
    @Query(value = "SELECT * FROM otp_verifications WHERE phone_number = :phoneNumber AND is_verified = true AND expires_at > :currentTime ORDER BY created_at DESC LIMIT 1", nativeQuery = true)
    Optional<OtpVerification> findLatestVerifiedOtpByPhoneNumber(@Param("phoneNumber") String phoneNumber, @Param("currentTime") OffsetDateTime currentTime);
    
    @Query(value = "SELECT * FROM otp_verifications WHERE phone_number = :phoneNumber AND otp_code = :otpCode AND is_verified = false AND expires_at > :currentTime LIMIT 1", nativeQuery = true)
    Optional<OtpVerification> findValidOtpByPhoneNumberAndCode(@Param("phoneNumber") String phoneNumber, @Param("otpCode") String otpCode, @Param("currentTime") OffsetDateTime currentTime);
    
    @Modifying
    @Query(value = "DELETE FROM otp_verifications WHERE phone_number = :phoneNumber AND is_verified = true", nativeQuery = true)
    void deleteByPhoneNumberAndIsVerifiedTrue(@Param("phoneNumber") String phoneNumber);
    
    @Modifying
    @Query(value = "DELETE FROM otp_verifications WHERE expires_at < :currentTime", nativeQuery = true)
    void deleteExpiredOtps(@Param("currentTime") OffsetDateTime currentTime);
}

