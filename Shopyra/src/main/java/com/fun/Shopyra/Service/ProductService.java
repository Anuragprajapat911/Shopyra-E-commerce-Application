package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.CategoryDto;
import com.fun.Shopyra.DTO.ProductDto;
import com.fun.Shopyra.Exception.BadRequestException;
import com.fun.Shopyra.Exception.DuplicateResourceException;
import com.fun.Shopyra.Exception.ResourceNotFoundException;
import com.fun.Shopyra.Models.Category;
import com.fun.Shopyra.Models.Product;
import com.fun.Shopyra.Repository.CartRepository;
import com.fun.Shopyra.Repository.CategoryRepository;
import com.fun.Shopyra.Repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CartRepository cartRepository;

    @Transactional(readOnly = true)
    public Page<ProductDto.ProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findByActiveTrue(pageable)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto.ProductResponse> getProductsByCategory(Long categoryId, Pageable pageable) {
        return productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public Page<ProductDto.ProductResponse> searchProducts(String query, Pageable pageable) {
        return productRepository.searchProducts(query, pageable)
                .map(this::toDto);
    }

    @Transactional(readOnly = true)
    public ProductDto.ProductResponse getProductById(Long id) {
        Product product = findActiveProductById(id);
        return toDto(product);
    }

    public Product getProductEntityById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    @Transactional
    public ProductDto.ProductResponse createProduct(ProductDto.CreateRequest request) {
        if (productRepository.findBySku(request.getSku()).isPresent()) {
            throw new DuplicateResourceException("Product with SKU already exists: " + request.getSku());
        }

        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .sku(request.getSku())
                .price(request.getPrice())
                .discountPrice(request.getDiscountPrice())
                .stock(request.getStock())
                .imageUrl(request.getImageUrl())
                .images(request.getImages())
                .category(category)
                .active(true)
                .build();

        return toDto(productRepository.save(product));
    }

    @Transactional
    public ProductDto.ProductResponse updateProduct(Long id, ProductDto.UpdateRequest request) {
        Product product = getProductEntityById(id);

        if (request.getName() != null) product.setName(request.getName());
        if (request.getDescription() != null) product.setDescription(request.getDescription());
        if (request.getPrice() != null) product.setPrice(request.getPrice());
        if (request.getDiscountPrice() != null) product.setDiscountPrice(request.getDiscountPrice());
        if (request.getStock() != null) product.setStock(request.getStock());
        if (request.getImageUrl() != null) product.setImageUrl(request.getImageUrl());
        if (request.getImages() != null) product.setImages(request.getImages());
        if (request.getActive() != null) product.setActive(request.getActive());

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category", request.getCategoryId()));
            product.setCategory(category);
        }

        return toDto(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = getProductEntityById(id);
        // Soft delete - mark inactive
        product.setActive(false);
        productRepository.save(product);
    }

    @Transactional
    public void hardDeleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product", id);
        }
        Long orderItemCount = productRepository.countOrderItemsByProductId(id);
        if (orderItemCount != null && orderItemCount > 0) {
            throw new BadRequestException(
                    "Cannot hard delete product because it is used in past orders. Use soft delete instead.");
        }
        // Remove dependent cart rows first to satisfy FK constraints.
        cartRepository.deleteCartItemsByProductId(id);
        productRepository.deleteById(id);
    }

    @Transactional
    public ProductDto.ProductResponse restoreProduct(Long id) {
        Product product = getProductEntityById(id);
        product.setActive(true);
        return toDto(productRepository.save(product));
    }

    // Admin: view all including inactive
    @Transactional(readOnly = true)
    public Page<ProductDto.ProductResponse> getAllProductsAdmin(Pageable pageable) {
        return productRepository.findAll(pageable).map(this::toDto);
    }

    private Product findActiveProductById(Long id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    public ProductDto.ProductResponse toDto(Product product) {
        ProductDto.ProductResponse dto = new ProductDto.ProductResponse();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setSku(product.getSku());
        dto.setPrice(product.getPrice());
        dto.setDiscountPrice(product.getDiscountPrice());
        dto.setStock(product.getStock());
        dto.setImageUrl(product.getImageUrl());
        dto.setImages(product.getImages() == null ? null : new ArrayList<>(product.getImages()));
        dto.setActive(product.isActive());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());

        if (product.getCategory() != null) {
            Category category = product.getCategory();
            CategoryDto.CategoryResponse categoryDto = new CategoryDto.CategoryResponse();
            categoryDto.setId(category.getId());
            categoryDto.setName(category.getName());
            categoryDto.setSlug(category.getSlug());
            categoryDto.setDescription(category.getDescription());
            categoryDto.setParentId(category.getParent() != null ? category.getParent().getId() : null);
            dto.setCategory(categoryDto);
        }
        return dto;
    }
}
