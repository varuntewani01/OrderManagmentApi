package com.example.orderManagment.util;

import com.example.orderManagment.dto.CreateOrderRequest;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class RequestHashUtil {
    public String generatedHash(CreateOrderRequest request){

        String canonicalRequest = String.join("|",
                request.getCustomerId().toString(),
                request.getCustomerName(),
                request.getProductName(),
                request.getQuantity().toString(),
                request.getAmount()
                        .stripTrailingZeros()
                        .toPlainString()
        );

        MessageDigest md = null;
        try {
            md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonicalRequest.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("SHA-256 algorithm is unavailable",e);
        }
        }
}
