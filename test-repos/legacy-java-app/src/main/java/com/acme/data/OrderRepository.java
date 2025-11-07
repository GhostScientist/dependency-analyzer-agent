package com.acme.data;

import com.acme.core.*;
import com.acme.utils.ApplicationUtility;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Repository;
import org.hibernate.*;
import org.hibernate.criterion.Restrictions;
import org.apache.log4j.Logger;
import java.util.*;

/**
 * OrderRepository - Data access layer with tight coupling violations
 * 
 * This repository violates several principles:
 * - Contains business logic (should be in service layer)
 * - Direct dependency on utility classes
 * - Mixed concerns (data access + validation + caching)
 * - Tight coupling to Hibernate implementation
 * 
 * Modern .NET equivalent would use:
 * - Entity Framework Core with proper abstractions
 * - Repository pattern with interfaces
 * - Separate business logic into domain services
 */
@Repository
public class OrderRepository {
    
    private static final Logger logger = Logger.getLogger(OrderRepository.class);
    
    @Autowired
    private SessionFactory sessionFactory;
    
    // Tight coupling - repository should not depend on utility classes
    @Autowired
    private ApplicationUtility applicationUtility;
    
    /**
     * Save order with business logic mixed in data layer
     */
    public Long save(Order order) {
        logger.info("Saving order for customer: " + order.getCustomerId());
        
        try {
            Session session = sessionFactory.getCurrentSession();
            
            // Business validation in data layer (wrong layer)
            if (order.getCustomerId() == null) {
                throw new IllegalArgumentException("Customer ID is required");
            }
            
            if (order.getTotalAmount() == null || order.getTotalAmount().signum() <= 0) {
                throw new IllegalArgumentException("Invalid order total");
            }
            
            // Cache interaction in data layer
            String cacheKey = "customer_orders_" + order.getCustomerId();
            applicationUtility.clearCache(cacheKey);
            
            // Save order
            Long orderId = (Long) session.save(order);
            
            // Business logic in data layer - update customer statistics
            updateCustomerOrderStatistics(order.getCustomerId());
            
            // Audit logging in data layer
            applicationUtility.logUserAction(order.getCustomerId(), "ORDER_SAVED", "Order ID: " + orderId);
            
            return orderId;
            
        } catch (Exception e) {
            logger.error("Failed to save order", e);
            throw new RuntimeException("Order save failed", e);
        }
    }
    
    /**
     * Find order by ID with caching logic
     */
    public Order findById(Long orderId) {
        logger.info("Finding order by ID: " + orderId);
        
        try {
            // Check cache first (caching logic in data layer)
            String cacheKey = "order_" + orderId;
            Order cachedOrder = (Order) applicationUtility.getCachedValue(cacheKey);
            if (cachedOrder != null) {
                logger.info("Order found in cache: " + orderId);
                return cachedOrder;
            }
            
            Session session = sessionFactory.getCurrentSession();
            Order order = (Order) session.get(Order.class, orderId);
            
            // Store in cache
            if (order != null) {
                applicationUtility.cacheValue(cacheKey, order);
            }
            
            return order;
            
        } catch (Exception e) {
            logger.error("Failed to find order: " + orderId, e);
            return null;
        }
    }
    
    /**
     * Find orders by customer with business logic
     */
    public List<Order> findByCustomerId(Long customerId) {
        logger.info("Finding orders for customer: " + customerId);
        
        try {
            // Check cache first
            String cacheKey = "customer_orders_" + customerId;
            List<Order> cachedOrders = (List<Order>) applicationUtility.getCachedValue(cacheKey);
            if (cachedOrders != null) {
                logger.info("Customer orders found in cache: " + customerId);
                return cachedOrders;
            }
            
            Session session = sessionFactory.getCurrentSession();
            Criteria criteria = session.createCriteria(Order.class);
            criteria.add(Restrictions.eq("customerId", customerId));
            criteria.addOrder(org.hibernate.criterion.Order.desc("createdDate"));
            
            List<Order> orders = criteria.list();
            
            // Business logic in data layer - filter based on customer status
            List<Order> filteredOrders = new ArrayList<>();
            for (Order order : orders) {
                // This business logic should be in service layer
                if (isOrderVisibleToCustomer(order, customerId)) {
                    filteredOrders.add(order);
                }
            }
            
            // Cache the results
            applicationUtility.cacheValue(cacheKey, filteredOrders);
            
            return filteredOrders;
            
        } catch (Exception e) {
            logger.error("Failed to find customer orders: " + customerId, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Update order with validation and side effects
     */
    public void update(Order order) {
        logger.info("Updating order: " + order.getId());
        
        try {
            Session session = sessionFactory.getCurrentSession();
            
            // Business validation in data layer
            Order existingOrder = findById(order.getId());
            if (existingOrder == null) {
                throw new IllegalArgumentException("Order not found for update");
            }
            
            // Business logic - status transition validation
            if (!isValidStatusTransition(existingOrder.getStatus(), order.getStatus())) {
                throw new IllegalStateException("Invalid status transition: " + 
                    existingOrder.getStatus() + " -> " + order.getStatus());
            }
            
            // Update timestamp
            order.setUpdatedDate(new Date());
            
            session.update(order);
            
            // Clear related caches
            applicationUtility.clearCache("order_" + order.getId());
            applicationUtility.clearCache("customer_orders_" + order.getCustomerId());
            
            // Audit logging
            applicationUtility.logUserAction(order.getCustomerId(), "ORDER_UPDATED", 
                "Order: " + order.getId() + " Status: " + order.getStatus());
            
        } catch (Exception e) {
            logger.error("Failed to update order: " + order.getId(), e);
            throw new RuntimeException("Order update failed", e);
        }
    }
    
    /**
     * Save order item with inventory validation
     */
    public void saveOrderItem(OrderItem item) {
        logger.info("Saving order item: " + item.getProductId());
        
        try {
            Session session = sessionFactory.getCurrentSession();
            
            // Business validation in data layer
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Invalid quantity");
            }
            
            if (item.getPrice() == null || item.getPrice().signum() <= 0) {
                throw new IllegalArgumentException("Invalid price");
            }
            
            // Business logic - check inventory availability
            if (!checkInventoryAvailability(item.getProductId(), item.getQuantity())) {
                throw new IllegalStateException("Insufficient inventory for product: " + item.getProductId());
            }
            
            session.save(item);
            
            // Clear product cache
            applicationUtility.clearCache("product_" + item.getProductId());
            
        } catch (Exception e) {
            logger.error("Failed to save order item", e);
            throw new RuntimeException("Order item save failed", e);
        }
    }
    
    /**
     * Find order items with product details
     */
    public List<OrderItem> findOrderItems(Long orderId) {
        logger.info("Finding order items for order: " + orderId);
        
        try {
            Session session = sessionFactory.getCurrentSession();
            
            // Complex query with joins (should use proper ORM mapping)
            String hql = "SELECT oi, p FROM OrderItem oi JOIN Product p ON oi.productId = p.id " +
                        "WHERE oi.orderId = :orderId ORDER BY oi.id";
            
            Query query = session.createQuery(hql);
            query.setParameter("orderId", orderId);
            
            List<Object[]> results = query.list();
            List<OrderItem> orderItems = new ArrayList<>();
            
            for (Object[] result : results) {
                OrderItem item = (OrderItem) result[0];
                Product product = (Product) result[1];
                
                // Set product details (mixing concerns)
                item.setProductName(product.getName());
                item.setProductSku(product.getSku());
                
                orderItems.add(item);
            }
            
            return orderItems;
            
        } catch (Exception e) {
            logger.error("Failed to find order items: " + orderId, e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Get order statistics - reporting logic in data layer
     */
    public Map<String, Object> getOrderStatistics(Date startDate, Date endDate) {
        logger.info("Generating order statistics");
        
        try {
            // Complex reporting query in data layer (should be in service/reporting layer)
            String sql = "SELECT " +
                        "COUNT(*) as total_orders, " +
                        "SUM(total_amount) as total_revenue, " +
                        "AVG(total_amount) as avg_order_value, " +
                        "COUNT(DISTINCT customer_id) as unique_customers " +
                        "FROM orders " +
                        "WHERE created_date BETWEEN ? AND ? AND status = 'COMPLETED'";
            
            List<Map<String, Object>> results = applicationUtility.executeRawQuery(sql, startDate, endDate);
            
            if (!results.isEmpty()) {
                return results.get(0);
            }
            
            return new HashMap<>();
            
        } catch (Exception e) {
            logger.error("Failed to generate order statistics", e);
            return new HashMap<>();
        }
    }
    
    /**
     * Delete order with cascade logic
     */
    public void delete(Long orderId) {
        logger.info("Deleting order: " + orderId);
        
        try {
            Session session = sessionFactory.getCurrentSession();
            
            Order order = findById(orderId);
            if (order == null) {
                throw new IllegalArgumentException("Order not found for deletion");
            }
            
            // Business validation in data layer
            if ("COMPLETED".equals(order.getStatus()) || "SHIPPED".equals(order.getStatus())) {
                throw new IllegalStateException("Cannot delete completed or shipped orders");
            }
            
            // Cascade delete order items
            String deleteItemsHql = "DELETE FROM OrderItem WHERE orderId = :orderId";
            Query deleteItemsQuery = session.createQuery(deleteItemsHql);
            deleteItemsQuery.setParameter("orderId", orderId);
            deleteItemsQuery.executeUpdate();
            
            // Delete order
            session.delete(order);
            
            // Clear caches
            applicationUtility.clearCache("order_" + orderId);
            applicationUtility.clearCache("customer_orders_" + order.getCustomerId());
            
            // Audit logging
            applicationUtility.logUserAction(order.getCustomerId(), "ORDER_DELETED", "Order ID: " + orderId);
            
        } catch (Exception e) {
            logger.error("Failed to delete order: " + orderId, e);
            throw new RuntimeException("Order deletion failed", e);
        }
    }
    
    /**
     * Private helper methods with business logic (wrong layer)
     */
    private void updateCustomerOrderStatistics(Long customerId) {
        try {
            // This business logic should be in service layer
            String sql = "UPDATE customers SET " +
                        "order_count = (SELECT COUNT(*) FROM orders WHERE customer_id = ? AND status != 'CANCELLED'), " +
                        "total_spent = (SELECT SUM(total_amount) FROM orders WHERE customer_id = ? AND status = 'COMPLETED') " +
                        "WHERE id = ?";
            
            applicationUtility.executeRawQuery(sql, customerId, customerId, customerId);
            
        } catch (Exception e) {
            logger.error("Failed to update customer statistics: " + customerId, e);
        }
    }
    
    private boolean isOrderVisibleToCustomer(Order order, Long customerId) {
        // Business logic in data layer
        if (!order.getCustomerId().equals(customerId)) {
            return false;
        }
        
        // Hide cancelled orders older than 30 days
        if ("CANCELLED".equals(order.getStatus())) {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -30);
            return order.getCreatedDate().after(cal.getTime());
        }
        
        return true;
    }
    
    private boolean isValidStatusTransition(String fromStatus, String toStatus) {
        // Business logic in data layer
        Map<String, List<String>> validTransitions = new HashMap<>();
        validTransitions.put("PENDING", Arrays.asList("CONFIRMED", "CANCELLED"));
        validTransitions.put("CONFIRMED", Arrays.asList("PAID", "CANCELLED"));
        validTransitions.put("PAID", Arrays.asList("SHIPPED", "CANCELLED"));
        validTransitions.put("SHIPPED", Arrays.asList("COMPLETED"));
        validTransitions.put("COMPLETED", Arrays.asList()); // Final state
        validTransitions.put("CANCELLED", Arrays.asList()); // Final state
        
        List<String> allowedTransitions = validTransitions.get(fromStatus);
        return allowedTransitions != null && allowedTransitions.contains(toStatus);
    }
    
    private boolean checkInventoryAvailability(Long productId, Integer quantity) {
        try {
            // This should use ProductRepository, but creates tight coupling
            String sql = "SELECT inventory_count FROM products WHERE id = ?";
            List<Map<String, Object>> results = applicationUtility.executeRawQuery(sql, productId);
            
            if (!results.isEmpty()) {
                Integer inventory = (Integer) results.get(0).get("inventory_count");
                return inventory >= quantity;
            }
            
            return false;
            
        } catch (Exception e) {
            logger.error("Inventory check failed for product: " + productId, e);
            return false;
        }
    }
}