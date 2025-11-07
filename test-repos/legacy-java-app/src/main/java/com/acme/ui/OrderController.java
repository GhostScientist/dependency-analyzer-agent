package com.acme.ui;

import com.acme.core.*;
import com.acme.data.*;
import com.acme.utils.ApplicationUtility;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.web.servlet.ModelAndView;
import org.apache.log4j.Logger;
import javax.servlet.http.*;
import java.math.BigDecimal;
import java.util.*;

/**
 * OrderController - UI layer with tight coupling violations
 * 
 * This controller violates layered architecture by:
 * - Directly accessing data repositories (bypassing service layer)
 * - Containing business logic that should be in service layer
 * - Direct dependency on utility classes
 * - Session management mixed with business logic
 * 
 * Modern .NET equivalent would be:
 * - ASP.NET Core Web API with proper layering
 * - Dependency injection with interfaces
 * - Separate DTOs for data transfer
 * - Business logic in domain services
 */
@Controller
@RequestMapping("/orders")
public class OrderController {
    
    private static final Logger logger = Logger.getLogger(OrderController.class);
    
    // Service layer dependencies
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private CustomerService customerService;
    
    // VIOLATION: UI layer directly accessing data layer
    @Autowired
    private OrderRepository orderRepository;
    
    @Autowired
    private ProductRepository productRepository;
    
    // VIOLATION: UI layer depending on utility classes
    @Autowired
    private ApplicationUtility applicationUtility;
    
    /**
     * Display order list with business logic in controller
     */
    @RequestMapping(value = "/list", method = RequestMethod.GET)
    public ModelAndView listOrders(HttpServletRequest request, 
                                  @RequestParam(required = false) String status,
                                  @RequestParam(required = false) String dateRange) {
        
        logger.info("Displaying order list");
        
        try {
            ModelAndView mav = new ModelAndView("orders/list");
            
            // Session management in controller
            Long customerId = applicationUtility.getCurrentCustomerId(request);
            if (customerId == null) {
                return new ModelAndView("redirect:/login");
            }
            
            // Business logic in controller layer
            List<Order> orders;
            if ("admin".equals(getUserRole(request))) {
                // Admin sees all orders - direct data access
                orders = getAllOrdersWithFilters(status, dateRange);
            } else {
                // Customer sees only their orders
                orders = orderService.getCustomerOrders(customerId);
            }
            
            // Data transformation in controller
            List<OrderDisplayDto> orderDisplayList = new ArrayList<>();
            for (Order order : orders) {
                OrderDisplayDto dto = new OrderDisplayDto();
                dto.setOrderId(order.getId());
                dto.setStatus(order.getStatus());
                dto.setTotalAmount(order.getTotalAmount());
                dto.setCreatedDate(order.getCreatedDate());
                
                // Business logic - calculate display status
                dto.setDisplayStatus(calculateDisplayStatus(order));
                
                // Additional data fetching in controller
                Customer customer = customerService.getCustomerById(order.getCustomerId());
                if (customer != null) {
                    dto.setCustomerName(customer.getFirstName() + " " + customer.getLastName());
                }
                
                orderDisplayList.add(dto);
            }
            
            // More business logic in controller
            Map<String, Object> statistics = calculateOrderStatistics(orderDisplayList);
            
            mav.addObject("orders", orderDisplayList);
            mav.addObject("statistics", statistics);
            mav.addObject("currentStatus", status);
            
            return mav;
            
        } catch (Exception e) {
            logger.error("Failed to display order list", e);
            ModelAndView errorView = new ModelAndView("error");
            errorView.addObject("message", "Failed to load orders");
            return errorView;
        }
    }
    
    /**
     * Create new order with complex business logic in controller
     */
    @RequestMapping(value = "/create", method = RequestMethod.POST)
    public ModelAndView createOrder(HttpServletRequest request,
                                   @RequestParam("productIds") List<Long> productIds,
                                   @RequestParam("quantities") List<Integer> quantities) {
        
        logger.info("Creating new order");
        
        try {
            // Session validation in controller
            Long customerId = applicationUtility.getCurrentCustomerId(request);
            if (customerId == null) {
                return new ModelAndView("redirect:/login");
            }
            
            // Business validation in controller
            if (productIds.size() != quantities.size()) {
                ModelAndView errorView = new ModelAndView("orders/create");
                errorView.addObject("error", "Product and quantity arrays must match");
                return errorView;
            }
            
            // Business logic in controller - validate customer eligibility
            if (!customerService.isCustomerEligible(customerId)) {
                ModelAndView errorView = new ModelAndView("orders/create");
                errorView.addObject("error", "Customer not eligible for orders");
                return errorView;
            }
            
            // Data access in controller - build order items
            List<OrderItem> items = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            
            for (int i = 0; i < productIds.size(); i++) {
                Long productId = productIds.get(i);
                Integer quantity = quantities.get(i);
                
                // Direct data access in controller
                Product product = productRepository.findById(productId);
                if (product == null) {
                    ModelAndView errorView = new ModelAndView("orders/create");
                    errorView.addObject("error", "Product not found: " + productId);
                    return errorView;
                }
                
                // Business validation in controller
                if (product.getInventoryCount() < quantity) {
                    ModelAndView errorView = new ModelAndView("orders/create");
                    errorView.addObject("error", "Insufficient inventory for: " + product.getName());
                    return errorView;
                }
                
                // Business calculation in controller
                BigDecimal itemPrice = product.getPrice();
                BigDecimal itemTotal = itemPrice.multiply(new BigDecimal(quantity));
                totalAmount = totalAmount.add(itemTotal);
                
                OrderItem item = new OrderItem();
                item.setProductId(productId);
                item.setQuantity(quantity);
                item.setPrice(itemPrice);
                items.add(item);
            }
            
            // Business logic - apply discounts in controller
            BigDecimal discountAmount = calculateCustomerDiscount(customerId, totalAmount);
            if (discountAmount.compareTo(BigDecimal.ZERO) > 0) {
                totalAmount = totalAmount.subtract(discountAmount);
            }
            
            // Create order through service
            Long orderId = orderService.createOrder(customerId, items);
            
            // Update session data in controller
            HttpSession session = request.getSession();
            session.setAttribute("lastOrderId", orderId);
            session.setAttribute("lastOrderTotal", totalAmount);
            
            // Redirect to confirmation
            ModelAndView successView = new ModelAndView("redirect:/orders/confirmation");
            successView.addObject("orderId", orderId);
            
            return successView;
            
        } catch (Exception e) {
            logger.error("Failed to create order", e);
            ModelAndView errorView = new ModelAndView("orders/create");
            errorView.addObject("error", "Order creation failed: " + e.getMessage());
            return errorView;
        }
    }
    
    /**
     * Order details with direct data access
     */
    @RequestMapping(value = "/{orderId}", method = RequestMethod.GET)
    public ModelAndView viewOrder(@PathVariable Long orderId, HttpServletRequest request) {
        
        logger.info("Viewing order details: " + orderId);
        
        try {
            ModelAndView mav = new ModelAndView("orders/details");
            
            // Session management
            Long customerId = applicationUtility.getCurrentCustomerId(request);
            if (customerId == null) {
                return new ModelAndView("redirect:/login");
            }
            
            // Direct data access instead of using service
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                ModelAndView errorView = new ModelAndView("error");
                errorView.addObject("message", "Order not found");
                return errorView;
            }
            
            // Security check in controller (should be in service)
            if (!order.getCustomerId().equals(customerId) && !isAdmin(request)) {
                ModelAndView errorView = new ModelAndView("error");
                errorView.addObject("message", "Access denied");
                return errorView;
            }
            
            // Get order items with direct data access
            List<OrderItem> orderItems = orderRepository.findOrderItems(orderId);
            
            // Enrich order items with product details in controller
            for (OrderItem item : orderItems) {
                Product product = productRepository.findById(item.getProductId());
                if (product != null) {
                    item.setProductName(product.getName());
                    item.setProductDescription(product.getDescription());
                    item.setProductImageUrl(product.getImageUrl());
                }
            }
            
            // Get customer details
            Customer customer = customerService.getCustomerById(order.getCustomerId());
            
            // Business logic - calculate order timeline
            Map<String, Date> timeline = calculateOrderTimeline(order);
            
            // Business logic - check if order can be modified
            boolean canModify = canModifyOrder(order);
            boolean canCancel = canCancelOrder(order);
            
            mav.addObject("order", order);
            mav.addObject("orderItems", orderItems);
            mav.addObject("customer", customer);
            mav.addObject("timeline", timeline);
            mav.addObject("canModify", canModify);
            mav.addObject("canCancel", canCancel);
            
            return mav;
            
        } catch (Exception e) {
            logger.error("Failed to view order: " + orderId, e);
            ModelAndView errorView = new ModelAndView("error");
            errorView.addObject("message", "Failed to load order details");
            return errorView;
        }
    }
    
    /**
     * Cancel order with business logic in controller
     */
    @RequestMapping(value = "/{orderId}/cancel", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> cancelOrder(@PathVariable Long orderId, 
                                          @RequestParam String reason,
                                          HttpServletRequest request) {
        
        logger.info("Cancelling order: " + orderId);
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Session validation
            Long customerId = applicationUtility.getCurrentCustomerId(request);
            if (customerId == null) {
                response.put("success", false);
                response.put("message", "Authentication required");
                return response;
            }
            
            // Direct data access in controller
            Order order = orderRepository.findById(orderId);
            if (order == null) {
                response.put("success", false);
                response.put("message", "Order not found");
                return response;
            }
            
            // Security validation in controller
            if (!order.getCustomerId().equals(customerId) && !isAdmin(request)) {
                response.put("success", false);
                response.put("message", "Access denied");
                return response;
            }
            
            // Business validation in controller
            if (!canCancelOrder(order)) {
                response.put("success", false);
                response.put("message", "Order cannot be cancelled in current status");
                return response;
            }
            
            // Business logic - calculate cancellation fee
            BigDecimal cancellationFee = calculateCancellationFee(order);
            
            // Use service for actual cancellation
            orderService.cancelOrder(orderId, reason);
            
            // Update customer data in controller
            if (cancellationFee.compareTo(BigDecimal.ZERO) > 0) {
                customerService.chargeCancellationFee(customerId, cancellationFee);
            }
            
            response.put("success", true);
            response.put("message", "Order cancelled successfully");
            response.put("cancellationFee", cancellationFee);
            
            return response;
            
        } catch (Exception e) {
            logger.error("Failed to cancel order: " + orderId, e);
            response.put("success", false);
            response.put("message", "Cancellation failed: " + e.getMessage());
            return response;
        }
    }
    
    /**
     * Order tracking with external API integration in controller
     */
    @RequestMapping(value = "/{orderId}/tracking", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> getOrderTracking(@PathVariable Long orderId, HttpServletRequest request) {
        
        logger.info("Getting order tracking: " + orderId);
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Session validation
            Long customerId = applicationUtility.getCurrentCustomerId(request);
            if (customerId == null) {
                response.put("error", "Authentication required");
                return response;
            }
            
            // Direct data access
            Order order = orderRepository.findById(orderId);
            if (order == null || !order.getCustomerId().equals(customerId)) {
                response.put("error", "Order not found or access denied");
                return response;
            }
            
            // External API integration in controller (should be in service)
            if (order.getTrackingNumber() != null) {
                Map<String, Object> trackingData = getShippingTrackingData(order.getTrackingNumber());
                response.put("tracking", trackingData);
            }
            
            // Business logic - calculate estimated delivery
            Date estimatedDelivery = calculateEstimatedDelivery(order);
            response.put("estimatedDelivery", estimatedDelivery);
            
            response.put("order", order);
            
            return response;
            
        } catch (Exception e) {
            logger.error("Failed to get order tracking: " + orderId, e);
            response.put("error", "Tracking lookup failed");
            return response;
        }
    }
    
    /**
     * Private helper methods with business logic (wrong layer)
     */
    private String getUserRole(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            return (String) session.getAttribute("userRole");
        }
        return "customer";
    }
    
    private boolean isAdmin(HttpServletRequest request) {
        return "admin".equals(getUserRole(request));
    }
    
    private List<Order> getAllOrdersWithFilters(String status, String dateRange) {
        // Direct SQL in controller
        StringBuilder sql = new StringBuilder("SELECT * FROM orders WHERE 1=1");
        List<Object> params = new ArrayList<>();
        
        if (status != null && !status.isEmpty()) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        
        if (dateRange != null && !dateRange.isEmpty()) {
            // Parse date range logic in controller
            String[] dates = dateRange.split(" to ");
            if (dates.length == 2) {
                sql.append(" AND created_date BETWEEN ? AND ?");
                params.add(dates[0]);
                params.add(dates[1]);
            }
        }
        
        sql.append(" ORDER BY created_date DESC LIMIT 1000");
        
        // Execute raw SQL in controller
        List<Map<String, Object>> results = applicationUtility.executeRawQuery(sql.toString(), params.toArray());
        
        // Convert results to Order objects in controller
        List<Order> orders = new ArrayList<>();
        for (Map<String, Object> row : results) {
            Order order = new Order();
            order.setId((Long) row.get("id"));
            order.setCustomerId((Long) row.get("customer_id"));
            order.setStatus((String) row.get("status"));
            order.setTotalAmount((BigDecimal) row.get("total_amount"));
            order.setCreatedDate((Date) row.get("created_date"));
            orders.add(order);
        }
        
        return orders;
    }
    
    private String calculateDisplayStatus(Order order) {
        // Business logic in controller
        String status = order.getStatus();
        Date createdDate = order.getCreatedDate();
        
        // Add time-based status modifications
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.HOUR, -24);
        
        if ("PENDING".equals(status) && createdDate.before(cal.getTime())) {
            return "PENDING (OVERDUE)";
        }
        
        if ("SHIPPED".equals(status)) {
            cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -7);
            if (createdDate.before(cal.getTime())) {
                return "SHIPPED (DELAYED)";
            }
        }
        
        return status;
    }
    
    private Map<String, Object> calculateOrderStatistics(List<OrderDisplayDto> orders) {
        // Business calculations in controller
        Map<String, Object> stats = new HashMap<>();
        
        int totalOrders = orders.size();
        BigDecimal totalRevenue = BigDecimal.ZERO;
        Map<String, Integer> statusCounts = new HashMap<>();
        
        for (OrderDisplayDto order : orders) {
            totalRevenue = totalRevenue.add(order.getTotalAmount());
            
            String status = order.getStatus();
            statusCounts.put(status, statusCounts.getOrDefault(status, 0) + 1);
        }
        
        stats.put("totalOrders", totalOrders);
        stats.put("totalRevenue", totalRevenue);
        stats.put("averageOrderValue", totalOrders > 0 ? 
            totalRevenue.divide(new BigDecimal(totalOrders), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO);
        stats.put("statusBreakdown", statusCounts);
        
        return stats;
    }
    
    private BigDecimal calculateCustomerDiscount(Long customerId, BigDecimal orderTotal) {
        // Business logic in controller
        try {
            Customer customer = customerService.getCustomerById(customerId);
            if (customer == null) return BigDecimal.ZERO;
            
            String loyaltyTier = customer.getLoyaltyTier();
            BigDecimal discountPercent = BigDecimal.ZERO;
            
            switch (loyaltyTier) {
                case "PLATINUM":
                    discountPercent = new BigDecimal("0.15"); // 15%
                    break;
                case "GOLD":
                    discountPercent = new BigDecimal("0.10"); // 10%
                    break;
                case "SILVER":
                    discountPercent = new BigDecimal("0.05"); // 5%
                    break;
                default:
                    discountPercent = BigDecimal.ZERO;
            }
            
            return orderTotal.multiply(discountPercent);
            
        } catch (Exception e) {
            logger.error("Discount calculation failed", e);
            return BigDecimal.ZERO;
        }
    }
    
    private Map<String, Date> calculateOrderTimeline(Order order) {
        // Business logic in controller
        Map<String, Date> timeline = new HashMap<>();
        timeline.put("created", order.getCreatedDate());
        timeline.put("updated", order.getUpdatedDate());
        timeline.put("shipped", order.getShippedDate());
        
        // Estimate completion date
        if (order.getShippedDate() != null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(order.getShippedDate());
            cal.add(Calendar.DAY_OF_MONTH, 5); // 5 days shipping
            timeline.put("estimatedCompletion", cal.getTime());
        }
        
        return timeline;
    }
    
    private boolean canModifyOrder(Order order) {
        // Business rules in controller
        return Arrays.asList("PENDING", "CONFIRMED").contains(order.getStatus());
    }
    
    private boolean canCancelOrder(Order order) {
        // Business rules in controller
        return !Arrays.asList("SHIPPED", "COMPLETED", "CANCELLED").contains(order.getStatus());
    }
    
    private BigDecimal calculateCancellationFee(Order order) {
        // Business logic in controller
        if ("CONFIRMED".equals(order.getStatus()) || "PAID".equals(order.getStatus())) {
            return order.getTotalAmount().multiply(new BigDecimal("0.05")); // 5% fee
        }
        return BigDecimal.ZERO;
    }
    
    private Date calculateEstimatedDelivery(Order order) {
        // Business logic in controller
        Calendar cal = Calendar.getInstance();
        
        if (order.getShippedDate() != null) {
            cal.setTime(order.getShippedDate());
            cal.add(Calendar.DAY_OF_MONTH, 5);
        } else {
            cal.add(Calendar.DAY_OF_MONTH, 10);
        }
        
        return cal.getTime();
    }
    
    private Map<String, Object> getShippingTrackingData(String trackingNumber) {
        // External API integration in controller (should be in service)
        Map<String, Object> trackingData = new HashMap<>();
        
        try {
            // Simulate external shipping API call
            trackingData.put("trackingNumber", trackingNumber);
            trackingData.put("status", "IN_TRANSIT");
            trackingData.put("lastUpdate", new Date());
            trackingData.put("estimatedDelivery", calculateEstimatedDelivery(null));
            
        } catch (Exception e) {
            logger.error("External tracking API failed", e);
            trackingData.put("error", "Tracking information unavailable");
        }
        
        return trackingData;
    }
}