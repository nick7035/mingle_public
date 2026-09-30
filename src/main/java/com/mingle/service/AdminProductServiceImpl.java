package com.mingle.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.AdminProductResponse;
import com.mingle.dto.AdminProductUpdateRequest;
import com.mingle.mapper.SubscriptionMapper;

@Service
public class AdminProductServiceImpl implements AdminProductService {

    /** 상품 설명(혜택 목록) 최대 길이 (mingle_products.description VARCHAR2(1000 CHAR)) */
    private static final int DESCRIPTION_MAX_LENGTH = 1000;

    @Autowired
    private SubscriptionMapper subscriptionMapper;

    @Override
    @Transactional(readOnly = true)
    public List<AdminProductResponse> getProducts() {
        return subscriptionMapper.selectAdminProducts();
    }

    @Override
    @Transactional
    public AdminProductResponse updateProduct(int productId, AdminProductUpdateRequest request) {

        if (productId <= 0 || request == null) {
            throw new IllegalArgumentException("상품 정보를 확인해 주세요.");
        }
        if (request.getPrice() == null || request.getPrice() < 0) {
            throw new IllegalArgumentException("가격은 0원 이상이어야 합니다.");
        }
        if (request.getDurationDays() == null || request.getDurationDays() <= 0) {
            throw new IllegalArgumentException("이용 기간은 1일 이상이어야 합니다.");
        }
        if (request.getDescription() == null || request.getDescription().trim().isEmpty()) {
            throw new IllegalArgumentException("상품 설명을 입력해 주세요.");
        }
        if (request.getDescription().trim().length() > DESCRIPTION_MAX_LENGTH) {
            throw new IllegalArgumentException("상품 설명은 " + DESCRIPTION_MAX_LENGTH + "자까지 입력할 수 있습니다.");
        }
        if (request.getActive() == null) {
            throw new IllegalArgumentException("판매 상태를 선택해 주세요.");
        }

        int updated = subscriptionMapper.updateProduct(
                productId,
                request.getPrice(),
                request.getDurationDays(),
                request.getDescription().trim(),
                request.getActive() ? 1 : 0);

        if (updated == 0) {
            throw new IllegalArgumentException("상품을 찾을 수 없습니다.");
        }

        return subscriptionMapper.selectAdminProduct(productId);
    }
}
