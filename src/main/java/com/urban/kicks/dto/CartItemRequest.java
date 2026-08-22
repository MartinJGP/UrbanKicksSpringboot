package com.urban.kicks.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRequest {
    private Integer productId;
    private Integer tallaId;
    private Integer colorId;
    private Integer quantity;
}

