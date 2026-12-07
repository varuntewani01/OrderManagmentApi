package com.example.orderManagment.controller;


import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.dto.OrderV2Response;
import com.example.orderManagment.mapper.OrderV2Mapper;
import com.example.orderManagment.service.DeliveryService;
import com.example.orderManagment.service.OrderService;
import com.example.orderManagment.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v2/orders")
public class OrderV2Controller {

private final OrderService orderService;
private final OrderV2Mapper orderV2Mapper;
private final DeliveryService deliveryService;
private final PaymentService paymentService;

    public OrderV2Controller(OrderService orderService, OrderV2Mapper orderV2Mapper, DeliveryService deliveryService, PaymentService paymentService) {
        this.orderService = orderService;
        this.orderV2Mapper = orderV2Mapper;
        this.deliveryService = deliveryService;
        this.paymentService = paymentService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderV2Response> getOrderById(@PathVariable Long id){

        OrderResponse order = orderService.getOrderById(id);

        OrderV2Response response = orderV2Mapper.toV2Response(order);

        response.setEstimatedDeliveryDate(deliveryService.calculateEstimatedDelivery(order));
        response.setPaymentStatus(paymentService.getPaymentStatus(order.getId()));

        return ResponseEntity.ok(response);
    }

}
