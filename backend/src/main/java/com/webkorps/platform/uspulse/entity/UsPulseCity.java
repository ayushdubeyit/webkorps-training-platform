package com.webkorps.platform.uspulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "us_pulse_cities")
@Getter
@Setter
@NoArgsConstructor
public class UsPulseCity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "city_key", nullable = false, unique = true, length = 60)
    private String cityKey;
    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;
    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;
    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;
    @Column(name = "time_zone", nullable = false, length = 80)
    private String timeZone;
    @Column(nullable = false)
    private boolean active = true;
}
