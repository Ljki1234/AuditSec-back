package com.monsite.monsite.Repository;

import com.monsite.monsite.Models.UserLoginHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserLoginHistoryRepository extends JpaRepository<UserLoginHistory, Long> {

    List<UserLoginHistory> findByUserIdOrderByLoginTimeDesc(Long userId);

    @Query("SELECT ulh FROM UserLoginHistory ulh WHERE ulh.user.id = :userId AND ulh.ipAddress = :ipAddress ORDER BY ulh.loginTime DESC")
    List<UserLoginHistory> findByUserIdAndIpAddress(@Param("userId") Long userId, @Param("ipAddress") String ipAddress);

    @Query("SELECT ulh FROM UserLoginHistory ulh WHERE ulh.user.id = :userId AND ulh.countryCode = :countryCode ORDER BY ulh.loginTime DESC")
    List<UserLoginHistory> findByUserIdAndCountryCode(@Param("userId") Long userId, @Param("countryCode") String countryCode);

    @Query("SELECT ulh FROM UserLoginHistory ulh WHERE ulh.user.id = :userId ORDER BY ulh.loginTime DESC LIMIT 1")
    Optional<UserLoginHistory> findLastLoginByUserId(@Param("userId") Long userId);

    @Query("SELECT COUNT(ulh) FROM UserLoginHistory ulh WHERE ulh.user.id = :userId AND ulh.ipAddress = :ipAddress")
    long countLoginsByUserIdAndIpAddress(@Param("userId") Long userId, @Param("ipAddress") String ipAddress);

    @Query("SELECT COUNT(ulh) FROM UserLoginHistory ulh WHERE ulh.user.id = :userId AND ulh.countryCode = :countryCode")
    long countLoginsByUserIdAndCountryCode(@Param("userId") Long userId, @Param("countryCode") String countryCode);
}
