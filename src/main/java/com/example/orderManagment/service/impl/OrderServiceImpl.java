package com.example.orderManagment.service.impl;

import com.example.orderManagment.dto.CreateOrderRequest;
import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.entity.IdempotencyRecord;
import com.example.orderManagment.entity.Order;
import com.example.orderManagment.entity.Status;
import com.example.orderManagment.exception.IdempotencyConflictException;
import com.example.orderManagment.exception.OrderNotFoundException;
import com.example.orderManagment.repository.IdempotencyRecordRepository;
import com.example.orderManagment.repository.OrderRepository;
import com.example.orderManagment.service.IdempotencyTransactionService;
import com.example.orderManagment.service.OrderService;
import com.example.orderManagment.util.RequestHashUtil;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final IdempotencyTransactionService transactionService;
    private final RequestHashUtil requestHashUtil;
    private final ObjectMapper objectMapper;

    public OrderServiceImpl(OrderRepository orderRepository, IdempotencyRecordRepository idempotencyRecordRepository, IdempotencyTransactionService transactionService, RequestHashUtil requestHashUtil, ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.transactionService = transactionService;
        this.requestHashUtil = requestHashUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public OrderResponse createOrder(String idempotencyKey,CreateOrderRequest orderRequest) {

        String requestHash = requestHashUtil.generatedHash(orderRequest);
        Optional<IdempotencyRecord> existingRecord = idempotencyRecordRepository.findByCustomerIdAndIdempotencyKey(orderRequest.getCustomerId(), idempotencyKey);

        if (existingRecord.isPresent()) {
            IdempotencyRecord record = existingRecord.get();

            if (!record.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException("Idempotency key already used with a different request");
            }

            try {
                return objectMapper.readValue(record.getResponsePayload(), OrderResponse.class);
            } catch (Exception ex) {
                throw new IllegalStateException(
                        "Unable to retrieve stored order response", ex);
            }
        }
        try {
            return transactionService.createOrder(idempotencyKey, orderRequest);
        }
        catch (DataIntegrityViolationException ex){
            return getExistingResponse(orderRequest.getCustomerId(),idempotencyKey,requestHash);
        }
    }

    private OrderResponse getExistingResponse(Long customerId,String idempotencyKey, String requestHash){
        IdempotencyRecord record = idempotencyRecordRepository.findByCustomerIdAndIdempotencyKey(customerId,idempotencyKey).orElseThrow(()-> new IllegalStateException("Idempotency record not found after duplicate request"));
    if(!record.getRequestHash().equals(requestHash)){
        throw new IdempotencyConflictException("Idempotency key already used with a different user");
    }
    try{
        return objectMapper.readValue(record.getResponsePayload(),OrderResponse.class);
    }catch (Exception ex){
        throw new IllegalStateException(
                "Unable to retrieve stored order response", ex);
    }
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
    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id){
        Order orderResponse = orderRepository.findById(id).orElseThrow(()->
        new OrderNotFoundException("Order not found with id: " + id));

        return mapToOrderResponse(orderResponse);
    }
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders(){
        List<Order> lstOrder = orderRepository.findAll();
        List<OrderResponse> lstOrderRes = new ArrayList<>();
        for(Order order : lstOrder){
            lstOrderRes.add(mapToOrderResponse(order));
        }
        return lstOrderRes;
    }
    @Override
    @Transactional
    public OrderResponse updateOrder(Long id,CreateOrderRequest orderRequest) {
         if(orderRequest==null)
            throw new RuntimeException("Order request cannot be null");

        Optional<Order> orderDB = orderRepository.findById(id);
        if(orderDB.isEmpty())
            throw new OrderNotFoundException("Order not found for given order id");

        Order orderEntity = orderDB.get();
        orderEntity.setProductName(orderRequest.getProductName());
        orderEntity.setCustomerName(orderRequest.getCustomerName());
        orderEntity.setQuantity(orderRequest.getQuantity());
        orderEntity.setAmount(orderRequest.getAmount());
        Order updateOrder = orderRepository.save(orderEntity);

        return mapToOrderResponse(updateOrder);

    }
    @Override
    @Transactional
    public void deleteOrder(Long id){

        Order order = orderRepository.findById(id).orElseThrow(()-> new OrderNotFoundException("order not found with id: "+  id));
        orderRepository.delete(order);
    }

    @Override
    @Transactional
    public OrderResponse updateOrderStatus(Long id, Status status) {
        Optional<Order> orderDB = orderRepository.findById(id);
        if(orderDB.isEmpty())
            throw new OrderNotFoundException("Order not found for given order id");
    Order order = orderDB.get();
    order.setStatus(status);
    return mapToOrderResponse(order);
    }

    @Override
    public Page<OrderResponse> getCustomerOrders(Long customerId, Status status, Pageable pageable) {

        Page<Order> orders = orderRepository.findCustomerOrders(customerId,status,pageable);

        return orders.map(this::mapToOrderResponse);
    }

}
