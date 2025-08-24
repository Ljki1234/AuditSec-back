package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {

    @Query("SELECT COUNT(la) FROM LoginAttempt la WHERE la.userId = :userId AND la.success = false AND la.attemptTime > :since")
    long countFailedAttemptsSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(la) FROM LoginAttempt la WHERE la.email = :email AND la.success = false AND la.attemptTime > :since")
    long countFailedAttemptsByEmailSince(@Param("email") String email, @Param("since") LocalDateTime since);

    @Query("SELECT la FROM LoginAttempt la WHERE la.userId = :userId ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findByUserIdOrderByAttemptTimeDesc(@Param("userId") Long userId);

    @Query("SELECT la FROM LoginAttempt la WHERE la.email = :email ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findByEmailOrderByAttemptTimeDesc(@Param("email") String email);

    @Query("SELECT la FROM LoginAttempt la WHERE la.userId = :userId AND la.attemptTime > :since ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findRecentAttemptsByUserId(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    @Query("SELECT la FROM LoginAttempt la WHERE la.email = :email AND la.attemptTime > :since ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findRecentAttemptsByEmail(@Param("email") String email, @Param("since") LocalDateTime since);

    @Query("SELECT la FROM LoginAttempt la WHERE la.ipAddress = :ipAddress AND la.attemptTime > :since ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findRecentAttemptsByIpAddress(@Param("ipAddress") String ipAddress, @Param("since") LocalDateTime since);

    @Query("SELECT la FROM LoginAttempt la WHERE la.userId = :userId AND la.success = true ORDER BY la.attemptTime DESC LIMIT 1")
    LoginAttempt findLastSuccessfulLogin(@Param("userId") Long userId);

    @Query("DELETE FROM LoginAttempt la WHERE la.attemptTime < :cutoff")
    void deleteOldAttempts(@Param("cutoff") LocalDateTime cutoff);
}
