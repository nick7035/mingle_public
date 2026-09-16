package com.mingle.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 구독 상품 (GET /api/subscriptions/products)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private int productId;
    private String name;
    private String tier;
    private String description;
    private int price;
    private int durationDays;
}
