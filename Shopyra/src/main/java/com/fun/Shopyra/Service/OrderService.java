package com.fun.Shopyra.Service;


import com.fun.Shopyra.DTO.OrderDto;
import com.fun.Shopyra.DTO.ProductDto;
import com.fun.Shopyra.DTO.UserDto;
import com.fun.Shopyra.Exception.BadRequestException;
import com.fun.Shopyra.Exception.ResourceNotFoundException;
import com.fun.Shopyra.Models.*;
import com.fun.Shopyra.Repository.OrderRepository;
import com.fun.Shopyra.Security.EmailService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final ProductService productService;
    private final EmailService emailService;
    private final ModelMapper modelMapper;

    @Transactional
    public OrderDto.OrderResponse createOrderFromCart(User user, OrderDto.CreateRequest request) {
        Cart cart = cartService.getOrCreateCart(user);

        if (cart.getCartItems().isEmpty()) {
            throw new BadRequestException("Cart is empty");
        }

        // Validate stock and build order items
        List<OrderItem> orderItems = cart.getCartItems().stream().map(cartItem -> {
            Product product = cartItem.getProduct();

            if (!product.isActive()) {
                throw new BadRequestException("Product no longer available: " + product.getName());
            }
            if (product.getStock() < cartItem.getQuantity()) {
                throw new BadRequestException("Insufficient stock for: " + product.getName());
            }

            // Deduct stock
            product.setStock(product.getStock() - cartItem.getQuantity());
            productService.getProductEntityById(product.getId()); // trigger save via JPA
            Product managedProduct =
                    productService.getProductEntityById(product.getId());
            managedProduct.setStock(managedProduct.getStock() - cartItem.getQuantity());

            return OrderItem.builder()
                    .product(product)
                    .quantity(cartItem.getQuantity())
                    .price(product.getDiscountPrice() != null ? product.getDiscountPrice() : product.getPrice())
                    .build();
        }).collect(Collectors.toList());

        BigDecimal total = orderItems.stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .shippingAddress(request.getShippingAddress())
                .totalAmount(total)
                .status(Order.OrderStatus.PENDING)
                .paid(false)
                .build();

        order = orderRepository.save(order);

        // Link items to order
        Order finalOrder = order;
        orderItems.forEach(item -> item.setOrder(finalOrder));
        order.setOrderItems(orderItems);
        order = orderRepository.save(order);

        // Clear cart
        cartService.clearCart(user);

        // Send confirmation email
        emailService.sendOrderConfirmationEmail(user, order);

        return toDto(order);
    }
    @Transactional(readOnly = true)
    public Page<OrderDto.OrderResponse> getUserOrders(Long userId, Pageable pageable) {
        return orderRepository.findByUserId(userId,  pageable).map(this::toDto);
    }
    @Transactional
    public OrderDto.OrderResponse getOrderById(Long id, User user) {
        Order order = findById(id);
        // Users can only see their own orders; admins can see all
        if (user.getRole() != User.Role.ROLE_ADMIN && !order.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Order", id);
        }
        return toDto(order);
    }

    public Page<OrderDto.OrderResponse> getAllOrders(Pageable pageable) {
        return orderRepository.findAllByOrderByCreatedAtDesc( pageable).map(this::toDto);
    }

    @Transactional
    public OrderDto.OrderResponse updateOrderStatus(Long id, OrderDto.UpdateStatusRequest request) {
        Order order = findById(id);
        order.setStatus(request.getStatus());
        Order saved = orderRepository.save(order);
        emailService.sendOrderStatusUpdateEmail(saved.getUser(), saved);
        return toDto(saved);
    }

    @Transactional
    public void cancelOrder(Long id, User user) {
        Order order = findById(id);

        if (!order.getUser().getId().equals(user.getId()) && user.getRole() != User.Role.ROLE_ADMIN) {
            throw new ResourceNotFoundException("Order", id);
        }
        if (order.getStatus() == Order.OrderStatus.DELIVERED || order.getStatus() == Order.OrderStatus.SHIPPED) {
            throw new BadRequestException("Cannot cancel order in status: " + order.getStatus());
        }

        // Restore stock
        order.getOrderItems().forEach(item -> {
            Product product = item.getProduct();
            if (product != null) {
                product.setStock(product.getStock() + item.getQuantity());
            }
        });

        order.setStatus(Order.OrderStatus.CANCELLED);
        orderRepository.save(order);
    }

    @Transactional(readOnly = true)
    public Order findById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    public Order findByOrderNumber(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
    }

    public Order findByRazorpayOrderId(String razorpayOrderId) {
        return orderRepository.findByRazorpayOrderId(razorpayOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found for payment"));
    }

    @Transactional
    public void markOrderPaid(Long orderId, String razorpayPaymentId, String razorpaySignature) {
        Order order = findById(orderId);
        order.setPaid(true);
        order.setStatus(Order.OrderStatus.CONFIRMED);
        order.setRazorpayPaymentId(razorpayPaymentId);
        order.setRazorpaySignature(razorpaySignature);
        orderRepository.save(order);
    }

    private String generateOrderNumber() {
        return "ORD-" + System.currentTimeMillis() + "-" +
                UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    OrderDto.OrderResponse toDto(Order order) {
        OrderDto.OrderResponse dto = new OrderDto.OrderResponse();
        dto.setId(order.getId());
        dto.setOrderNumber(order.getOrderNumber());
        dto.setStatus(order.getStatus());
        dto.setTotalAmount(order.getTotalAmount());
        dto.setShippingAddress(order.getShippingAddress());
        dto.setRazorpayOrderId(order.getRazorpayOrderId());
        dto.setPaid(order.isPaid());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setUpdatedAt(order.getUpdatedAt());
        if (order.getUser() != null) {
            dto.setUser(modelMapper.map(order.getUser(), UserDto.UserResponse.class));
        } else {
            UserDto.UserResponse userResponse = new UserDto.UserResponse();
            userResponse.setName("Deleted User");
            userResponse.setEmail("deleted@example.com");
            dto.setUser(userResponse);
        }

        if (order.getOrderItems() != null) {
            dto.setOrderItems(order.getOrderItems().stream().map(item -> {
                OrderDto.OrderItemResponse itemDto = new OrderDto.OrderItemResponse();
                itemDto.setId(item.getId());
                itemDto.setQuantity(item.getQuantity());
                itemDto.setPrice(item.getPrice());
                if (item.getProduct() != null) {
                    itemDto.setProduct(modelMapper.map(item.getProduct(), ProductDto.ProductResponse.class));
                } else {
                    ProductDto.ProductResponse productResponse = new ProductDto.ProductResponse();
                    productResponse.setName("Deleted Product");
                    productResponse.setSku("DELETED");
                    productResponse.setPrice(item.getPrice());
                    productResponse.setImageUrl("");
                    itemDto.setProduct(productResponse);
                }
                return itemDto;
            }).collect(Collectors.toList()));
        }
        return dto;
    }
}