package com.mingle.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AdminProductUpdateRequest {

    private Integer price;
    private Integer durationDays;
    private String description;
    private Boolean active;
}