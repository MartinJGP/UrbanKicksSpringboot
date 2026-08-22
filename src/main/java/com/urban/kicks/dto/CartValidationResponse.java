package com.urban.kicks.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartValidationResponse {
    private boolean valid;
    private Integer availableStock;
    private String message;
}

