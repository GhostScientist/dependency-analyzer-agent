package com.acme.core;

import com.acme.data.*;
import com.acme.utils.ApplicationUtility;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.apache.log4j.Logger;
import java.math.BigDecimal;
import java.util.*;

/**
 * OrderService - Part of circular dependency with CustomerService
 * 
 * This service contains business logic for order processing but creates
 * tight coupling by directly calling CustomerService, which in turn
 * calls back to OrderService. This creates a circular dependency that
 * makes the code difficult to test and maintain.
 * 
 * In modern .NET architecture, this would be resolved using:
 * - Domain events with MediatR
 * - Separate read/write models (CQRS)
 * - Dependency inversion with interfaces
 */
@Service
@Transactional
public class OrderService {
    
    private static final Logger logger = Logger.getLogger(OrderService.class);
    
    // Direct dependency on data layer - violates layered architecture
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    // Circular dependency problem - CustomerService also depends on OrderService
    @Autowired
    private CustomerService customerService;
    
    // God class dependency - creates tight coupling
    @Autowired
    private ApplicationUtility applicationUtility;
    
    /**
     * Create new order - contains business logic mixed with data access
     */
    public Long createOrder(Long customerId, List<OrderItem> items) {
        logger.info("Creating order for customer: " + customerId);
        
        try {
            // Validate customer using circular dependency
            if (!customerService.isCustomerEligible(customerId)) {
                throw new IllegalArgumentException("Customer not eligible for orders");
            }
            
            // Create order entity
            Order order = new Order();
            order.setCustomerId(customerId);
            order.setStatus("PENDING");
            order.setCreatedDate(new Date());
            
            // Calculate total using god class
            BigDecimal total = BigDecimal.ZERO;
            for (OrderItem item : items) {
                // Validate product availability
                if (!isProductAvailable(item.getProductId(), item.getQuantity())) {
                    throw new IllegalArgumentException("Product not available: " + item.getProductId());
                }
                
                BigDecimal itemTotal = item.getPrice().multiply(new BigDecimal(item.getQuantity()));
                total = total.add(itemTotal);
                
                // Update inventory using god class
                applicationUtility.updateInventory(item.getProductId(), item.getQuantity());
            }
            
            order.setTotalAmount(total);
            
            // Save order
            Long orderId = orderRepository.save(order);
            
            // Save order items
            for (OrderItem item : items) {
                item.setOrderId(orderId);
                orderRepository.saveOrderItem(item);
            }
            
            // Update customer order count through circular dependency
            customerService.incrementCustomerOrderCount(customerId);
            
            // Send confirmation email using god class
            applicationUtility.sendOrderConfirmationEmail(orderId);
            
            // Log audit trail using god class
            applicationUtility.logUserAction(customerId, "ORDER_CREATED", "Order ID: " + orderId);
            
            logger.info("Order created successfully: " + orderId);
            return orderId;
            
        } catch (Exception e) {
            logger.error("Failed to create order for customer: " + customerId, e);
            throw new RuntimeException("Order creation failed", e);
        }
    }
    
    /**
     * Update order status with side effects
     */
    public void updateOrderStatus(Long orderId, String newStatus) {
        logger.info("Updating order status: " + orderId + " to " + newStatus);
        
        try {
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                throw new IllegalArgumentException("Order not found: " + orderId);
            }
            
            String oldStatus = order.getStatus();
            order.setStatus(newStatus);
            orderRepository.update(order);
            
            // Business logic mixed with status update
            if ("COMPLETED".equals(newStatus) && !"COMPLETED".equals(oldStatus)) {
                // Update customer total spent using circular dependency
                customerService.updateCustomerTotalSpent(order.getCustomerId(), order.getTotalAmount());
                
                // Send completion notification using god class
                applicationUtility.sendOrderCompletionEmail(orderId);
            }
            
            if ("CANCELLED".equals(newStatus)) {
                // Restore inventory for cancelled orders
                List<OrderItem> items = orderRepository.findOrderItems(orderId);
                for (OrderItem item : items) {
                    // Negative quantity to restore inventory
                    applicationUtility.updateInventory(item.getProductId(), -item.getQuantity());
                }
            }
            
            // Audit logging
            applicationUtility.logUserAction(order.getCustomerId(), "ORDER_STATUS_UPDATED", 
                "Order: " + orderId + " Status: " + oldStatus + " -> " + newStatus);
            
        } catch (Exception e) {
            logger.error("Failed to update order status: " + orderId, e);
            throw new RuntimeException("Status update failed", e);
        }
    }
    
    /**
     * Get customer orders - creates tight coupling with customer service
     */
    public List<Order> getCustomerOrders(Long customerId) {
        logger.info("Retrieving orders for customer: " + customerId);
        
        // Validate customer exists using circular dependency
        if (!customerService.customerExists(customerId)) {
            throw new IllegalArgumentException("Customer not found: " + customerId);
        }
        
        return orderRepository.findByCustomerId(customerId);
    }
    
    /**
     * Calculate order totals - business logic in service layer
     */
    public BigDecimal calculateOrderTotal(Long orderId) {
        // Delegate to god class instead of proper domain logic
        return applicationUtility.calculateOrderTotal(orderId);
    }
    
    /**
     * Validate order data
     */
    public boolean validateOrder(Long orderId) {
        // Delegate to god class
        return applicationUtility.validateOrder(orderId);
    }
    
    /**
     * Process order payment - should be separate service
     */
    public boolean processOrderPayment(Long orderId, String cardNumber, String cvv) {
        logger.info("Processing payment for order: " + orderId);
        
        try {
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                return false;
            }
            
            // Use god class for payment processing
            boolean paymentSuccess = applicationUtility.processPayment(
                order.getTotalAmount(), cardNumber, cvv);
            
            if (paymentSuccess) {
                updateOrderStatus(orderId, "PAID");
                
                // Update customer payment history using circular dependency
                customerService.recordCustomerPayment(order.getCustomerId(), order.getTotalAmount());
            }
            
            return paymentSuccess;
            
        } catch (Exception e) {
            logger.error("Payment processing failed for order: " + orderId, e);
            return false;
        }
    }
    
    /**
     * Get order statistics - reporting logic in service layer
     */
    public Map<String, Object> getOrderStatistics(Date startDate, Date endDate) {
        // Delegate to god class for reporting
        return applicationUtility.generateSalesReport(startDate, endDate);
    }
    
    /**
     * Private helper method with direct database access
     */
    private boolean isProductAvailable(Long productId, Integer requestedQuantity) {
        try {
            Product product = productRepository.findById(productId);
            return product != null && product.getInventoryCount() >= requestedQuantity;
        } catch (Exception e) {
            logger.error("Product availability check failed: " + productId, e);
            return false;
        }
    }
    
    /**
     * Cancel order with complex business logic
     */
    public void cancelOrder(Long orderId, String reason) {
        logger.info("Cancelling order: " + orderId + " Reason: " + reason);
        
        try {
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                throw new IllegalArgumentException("Order not found: " + orderId);
            }
            
            if ("SHIPPED".equals(order.getStatus()) || "COMPLETED".equals(order.getStatus())) {
                throw new IllegalStateException("Cannot cancel shipped or completed order");
            }
            
            // Update status
            updateOrderStatus(orderId, "CANCELLED");
            
            // Notify customer using circular dependency
            customerService.notifyCustomerOrderCancelled(order.getCustomerId(), orderId, reason);
            
            // Audit trail
            applicationUtility.logUserAction(order.getCustomerId(), "ORDER_CANCELLED", 
                "Order: " + orderId + " Reason: " + reason);
            
        } catch (Exception e) {
            logger.error("Order cancellation failed: " + orderId, e);
            throw new RuntimeException("Cancellation failed", e);
        }
    }
    
    /**
     * Ship order - logistics logic mixed with order management
     */
    public void shipOrder(Long orderId, String trackingNumber) {
        logger.info("Shipping order: " + orderId + " Tracking: " + trackingNumber);
        
        try {
            Order order = orderRepository.findById(orderId);
            if (order == null || !"PAID".equals(order.getStatus())) {
                throw new IllegalStateException("Order not ready for shipping");
            }
            
            // Update tracking information
            order.setTrackingNumber(trackingNumber);
            order.setShippedDate(new Date());
            updateOrderStatus(orderId, "SHIPPED");
            
            // Notify customer using circular dependency
            customerService.notifyCustomerOrderShipped(order.getCustomerId(), orderId, trackingNumber);
            
        } catch (Exception e) {
            logger.error("Order shipping failed: " + orderId, e);
            throw new RuntimeException("Shipping failed", e);
        }
    }
}