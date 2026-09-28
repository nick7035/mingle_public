package com.mingle.restcontroller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mingle.dto.AdminProductResponse;
import com.mingle.dto.AdminProductUpdateRequest;
import com.mingle.service.AdminProductService;

/** 관리자 상품 편집 (/api/admin/** 는 ROLE_ADMIN만 접근 가능) */
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductRestController {

    @Autowired
    private AdminProductService adminProductService;

    @GetMapping
    public ResponseEntity<List<AdminProductResponse>> getProducts() {
        return ResponseEntity.ok(adminProductService.getProducts());
    }

    @PutMapping("/{productId:\\d+}")
    public ResponseEntity<AdminProductResponse> updateProduct(
            @PathVariable int productId,
            @RequestBody AdminProductUpdateRequest request) {
        return ResponseEntity.ok(adminProductService.updateProduct(productId, request));
    }
}
