package com.example.orderManagment.mapper;

import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.dto.OrderV2Response;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface OrderV2Mapper {


    @Mapping(target = "estimatedDeliveryDate", ignore = true)
    @Mapping(target = "paymentStatus", ignore = true)
    OrderV2Response toV2Response(OrderResponse order);
}
