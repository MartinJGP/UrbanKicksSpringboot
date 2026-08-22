package com.urban.kicks.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ColorDTO {
    private Integer id;
    private String name;
    private String hex;
    private boolean available;
    private Integer stock;
}

