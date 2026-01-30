package com.goaps.device;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {

    Optional<DeviceToken> findByToken(String token);

    @Query("select dt from DeviceToken dt where dt.user.id = :userId and dt.enabled = true")
    List<DeviceToken> findEnabledByUserId(@Param("userId") Integer userId);

    @Transactional
    @Modifying
    @Query("update DeviceToken dt set dt.enabled = false where dt.token in :tokens")
    void disableTokens(@Param("tokens") List<String> tokens);
}
