package com.urban.kicks.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvailabilityDTO {
    private Integer productId;
    private Integer tallaId;
    private Integer colorId;
    private boolean available;
    private Integer stock;
    private BigDecimal price;
}

