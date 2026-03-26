package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.CartDto;
import com.fun.Shopyra.Exception.BadRequestException;
import com.fun.Shopyra.Exception.ResourceNotFoundException;
import com.fun.Shopyra.Models.Cart;
import com.fun.Shopyra.Models.CartItem;
import com.fun.Shopyra.Models.Product;
import com.fun.Shopyra.Models.User;
import com.fun.Shopyra.Repository.CartRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final ProductService productService;
    private final ModelMapper modelMapper;

    public CartDto.CartResponse getCart(User user) {
        Cart cart = getOrCreateCart(user);
        return toDto(cart);
    }

    @Transactional
    public CartDto.CartResponse addItem(User user, CartDto.AddItemRequest request) {
        Product product = productService.getProductEntityById(request.getProductId());

        if (!product.isActive()) {
            throw new BadRequestException("Product is not available");
        }
        if (product.getStock() < request.getQuantity()) {
            throw new BadRequestException("Insufficient stock. Available: " + product.getStock());
        }

        Cart cart = getOrCreateCart(user);

        // Check if item already in cart
        cart.getCartItems().stream()
                .filter(item -> item.getProduct().getId().equals(product.getId()))
                .findFirst()
                .ifPresentOrElse(
                        item -> item.setQuantity(item.getQuantity() + request.getQuantity()),
                        () -> {
                            CartItem newItem = CartItem.builder()
                                    .cart(cart)
                                    .product(product)
                                    .quantity(request.getQuantity())
                                    .build();
                            cart.getCartItems().add(newItem);
                        }
                );

        return toDto(cartRepository.save(cart));
    }

    @Transactional
    public CartDto.CartResponse updateItem(User user, Long productId, CartDto.UpdateItemRequest request) {
        Cart cart = getOrCreateCart(user);

        if (request.getQuantity() == 0) {
            cart.getCartItems().removeIf(item -> item.getProduct().getId().equals(productId));
        } else {
            CartItem item = cart.getCartItems().stream()
                    .filter(i -> i.getProduct().getId().equals(productId))
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found in cart"));

            Product product = item.getProduct();
            if (product.getStock() < request.getQuantity()) {
                throw new BadRequestException("Insufficient stock. Available: " + product.getStock());
            }
            item.setQuantity(request.getQuantity());
        }

        return toDto(cartRepository.save(cart));
    }

    @Transactional
    public CartDto.CartResponse removeItem(User user, Long productId) {
        Cart cart = getOrCreateCart(user);
        cart.getCartItems().removeIf(item -> item.getProduct().getId().equals(productId));
        return toDto(cartRepository.save(cart));
    }

    @Transactional
    public void clearCart(User user) {
        Cart cart = getOrCreateCart(user);
        cart.getCartItems().clear();
        cartRepository.save(cart);
    }

    Cart getOrCreateCart(User user) {
        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Cart cart = Cart.builder()
                            .user(user)
                            .cartItems(new ArrayList<>())
                            .build();
                    return cartRepository.save(cart);
                });
    }

    private CartDto.CartResponse toDto(Cart cart) {
        CartDto.CartResponse dto = new CartDto.CartResponse();
        dto.setId(cart.getId());

        var items = cart.getCartItems().stream().map(item -> {
            CartDto.CartItemResponse itemDto = new CartDto.CartItemResponse();
            itemDto.setId(item.getId());
            itemDto.setProduct(productService.toDto(item.getProduct()));
            itemDto.setQuantity(item.getQuantity());
            itemDto.setSubtotal(item.getProduct().getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity())));
            return itemDto;
        }).collect(Collectors.toList());

        dto.setItems(items);
        dto.setTotal(cart.getTotal());
        dto.setItemCount(cart.getCartItems().size());
        return dto;
    }
}