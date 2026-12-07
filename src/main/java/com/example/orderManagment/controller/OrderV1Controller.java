package com.example.orderManagment.controller;

import com.example.orderManagment.dto.CreateOrderRequest;
import com.example.orderManagment.dto.OrderResponse;
import com.example.orderManagment.dto.UpdateOrderStatusRequest;
import com.example.orderManagment.entity.Status;
import com.example.orderManagment.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@Tag(
        name = "Orders - V1",
        description = "Version 1 order management APIs"
)
public class OrderV1Controller {

    private final OrderService orderService;

    public OrderV1Controller(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(
            summary = "Create an order",
            description = "Creates a new order using an idempotency key"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Order created"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "409", description = "Idempotency conflict")
    })
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder( @RequestHeader("Idempotency-Key") @Parameter(
            name = "Idempotency-Key",
            description = "Unique key used to prevent duplicate order creation",
            required = true,
            in = ParameterIn.HEADER
    ) String idempotencyKey,@Valid @RequestBody CreateOrderRequest orderRequest) {
        OrderResponse response = orderService.createOrder(idempotencyKey,orderRequest);
        URI location = URI.create("/api/v1/orders/" + response.getId());
        return ResponseEntity.created(location).body(response);
    }

    @Operation(
            summary = "Get order by ID",
            description = "Retrieves order details using the unique order ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long id) {
        OrderResponse response = orderService.getOrderById(id);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @Operation(
            summary = "Get all orders",
            description = "Retrieves all orders from the system"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Orders retrieved successfully")
    })

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        List<OrderResponse> lstResponse = orderService.getAllOrders();
        return ResponseEntity.status(HttpStatus.OK).body(lstResponse);
    }

    @Operation(
            summary = "Update an order",
            description = "Updates the details of an existing order"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })

    @PutMapping("/{id}")
    public ResponseEntity<OrderResponse> updateOrder(@PathVariable Long id, @Valid @RequestBody CreateOrderRequest orderRequest) {
        OrderResponse response = orderService.updateOrder(id, orderRequest);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }


    @Operation(
            summary = "Delete an order",
            description = "Deletes an existing order using its unique order ID"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Order deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        orderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Update order status",
            description = "Partially updates the status of an existing order"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Order status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status or request body"),
            @ApiResponse(responseCode = "404", description = "Order not found")
    })
    @PatchMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(@PathVariable Long id, @Valid @RequestBody UpdateOrderStatusRequest updateOrderStatus) {
        OrderResponse response = orderService.updateOrderStatus(id, updateOrderStatus.getStatus());
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @Operation(
            summary = "Get customer orders",
            description = "Retrieves customer orders with optional status filtering, sorting and pagination"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Customer orders retrieved successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination, sorting or status parameter")
    })
    @GetMapping("/customers/{customerId}/orders")
    public ResponseEntity<Page<OrderResponse>> getCustomerOrders(@PathVariable Long customerId,
                                                                 @RequestParam(required = false) Status status,
                                                                 @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<OrderResponse> response = orderService.getCustomerOrders(customerId, status, pageable);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
    @GetMapping("/test-logging")
    public ResponseEntity<Void> testLogging() {

        throw new RuntimeException("Testing production logging configuration");

    }

}
