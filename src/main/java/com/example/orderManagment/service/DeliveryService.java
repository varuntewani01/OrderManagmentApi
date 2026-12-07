package com.example.orderManagment.service;

import com.example.orderManagment.dto.OrderResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class DeliveryService {

public LocalDate calculateEstimatedDelivery(OrderResponse order){
    if(order.getCreatedAt() ==null){
        return null;
    }

    return order.getCreatedAt().toLocalDate().plusDays(3);
}


}
