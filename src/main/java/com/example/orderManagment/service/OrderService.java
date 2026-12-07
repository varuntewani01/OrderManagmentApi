package com.example.orderManagment.service;

import com.example.orderManagment.dto.CreateOrderRequest;
import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.dto.UpdateOrderStatusRequest;
import com.example.orderManagment.entity.Order;
import com.example.orderManagment.entity.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface OrderService {

    OrderResponse createOrder(String idempotencyKey,CreateOrderRequest orderRequest);

    OrderResponse getOrderById(Long id);

    List<OrderResponse> getAllOrders();

    OrderResponse updateOrder(Long id,CreateOrderRequest orderRequest);

     void deleteOrder(Long id);

    OrderResponse updateOrderStatus(Long id, Status updateOrderStatus);
    Page<OrderResponse>  getCustomerOrders(Long customerId, Status status, Pageable pageable);
}
