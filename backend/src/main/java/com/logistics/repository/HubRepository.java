package com.logistics.repository;

import com.logistics.entity.Hub;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HubRepository extends JpaRepository<Hub, Long> {

    boolean existsByHubCode(String hubCode);

    boolean existsByHubCodeAndHubIdNot(String hubCode, Long hubId);
}
