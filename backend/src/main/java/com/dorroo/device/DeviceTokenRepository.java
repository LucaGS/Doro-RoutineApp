package com.dorroo.device;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Integer> {
    Optional<DeviceToken> findByToken(String token);

    List<DeviceToken> findAllByUser_Id(Integer userId);

    void deleteAllByUser_Id(Integer userId);
}
