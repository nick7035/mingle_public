package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminProductResponse {

    private int productId;
    private String name;
    private String tier;
    private String description;
    private int price;
    private int durationDays;
    private boolean active;
}