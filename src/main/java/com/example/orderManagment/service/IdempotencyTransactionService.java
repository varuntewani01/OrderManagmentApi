package com.example.orderManagment.service;

import com.example.orderManagment.dto.CreateOrderRequest;
import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.entity.IdempotencyRecord;
import com.example.orderManagment.entity.IdempotencyStatus;
import com.example.orderManagment.entity.Order;
import com.example.orderManagment.entity.Status;
import com.example.orderManagment.repository.IdempotencyRecordRepository;
import com.example.orderManagment.repository.OrderRepository;
import com.example.orderManagment.util.RequestHashUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;


@Service
public class IdempotencyTransactionService {

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;
    private final RequestHashUtil requestHashUtil;

    public IdempotencyTransactionService(IdempotencyRecordRepository idempotencyRecordRepository, OrderRepository orderRepository, ObjectMapper objectMapper, RequestHashUtil requestHashUtil) {
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.orderRepository = orderRepository;
        this.objectMapper = objectMapper;
        this.requestHashUtil = requestHashUtil;
    }

    @Transactional
    public OrderResponse createOrder(String idempotencyKey, CreateOrderRequest request){
        String requestHash = requestHashUtil.generatedHash(request);
        IdempotencyRecord record = new IdempotencyRecord();
        record.setCustomerId(request.getCustomerId());
        record.setIdempotencyKey(idempotencyKey);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyStatus.PROCESSING);

        idempotencyRecordRepository.saveAndFlush(record);

        Order order = new Order();

        order.setProductName(request.getProductName());
        order.setCustomerName(request.getCustomerName());
        order.setCustomerId(request.getCustomerId());
        order.setQuantity(request.getQuantity());
        order.setAmount(request.getAmount());
        order.setStatus(Status.CREATED);

        Order savedOrder = orderRepository.save(order);

       OrderResponse response =  mapToOrderResponse(savedOrder);


        record.setOrderId(savedOrder.getId());
        record.setResponsePayload(objectMapper.writeValueAsString(response));
        record.setStatus(IdempotencyStatus.SUCCESS);

    return response;
    }
    private OrderResponse mapToOrderResponse(Order order){
        OrderResponse orderResponse = new OrderResponse();
        orderResponse.setId(order.getId());
        orderResponse.setCustomerName(order.getCustomerName());
        orderResponse.setProductName(order.getProductName());
        orderResponse.setCustomerId(order.getCustomerId());
        orderResponse.setQuantity(order.getQuantity());
        orderResponse.setAmount(order.getAmount());
        orderResponse.setStatus(order.getStatus());
        orderResponse.setCreatedAt(order.getCreatedAt());
        orderResponse.setUpdatedAt(order.getUpdatedAt());

        return orderResponse;
    }

}
