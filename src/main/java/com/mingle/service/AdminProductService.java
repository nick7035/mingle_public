package com.mingle.service;

import java.util.List;

import com.mingle.dto.AdminProductResponse;
import com.mingle.dto.AdminProductUpdateRequest;

public interface AdminProductService {

    List<AdminProductResponse> getProducts();

    AdminProductResponse updateProduct(int productId, AdminProductUpdateRequest request);
}
