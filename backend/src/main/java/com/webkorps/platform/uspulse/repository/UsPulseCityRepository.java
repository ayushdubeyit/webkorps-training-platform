package com.webkorps.platform.uspulse.repository;

import com.webkorps.platform.uspulse.entity.UsPulseCity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UsPulseCityRepository extends JpaRepository<UsPulseCity, Long> {
    List<UsPulseCity> findByActiveTrueOrderByDisplayNameAsc();
}
