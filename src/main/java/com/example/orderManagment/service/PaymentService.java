package com.example.orderManagment.service;


import org.springframework.stereotype.Service;

@Service
public class PaymentService {

public String getPaymentStatus(Long orderId){
    return "PAID";
}

}
