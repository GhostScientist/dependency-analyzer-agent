package com.acme.utils;

import com.acme.core.*;
import com.acme.data.*;
import com.acme.ui.*;
import java.sql.*;
import java.util.*;
import java.text.*;
import java.io.*;
import javax.servlet.http.*;
import org.springframework.beans.factory.annotation.*;
import org.hibernate.*;
import org.apache.log4j.Logger;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.regex.Pattern;

/**
 * ApplicationUtility - The God Class
 * 
 * WARNING: This class has grown organically over 15+ years and now contains
 * utilities for every conceivable business function. It violates multiple
 * SOLID principles and creates tight coupling throughout the application.
 * 
 * This represents a classic "God Class" anti-pattern that should be refactored
 * into multiple focused service classes in a modern .NET architecture.
 */
@Component
public class ApplicationUtility {
    
    private static final Logger logger = Logger.getLogger(ApplicationUtility.class);
    
    // Database connection management (should be in data layer)
    @Autowired
    private SessionFactory sessionFactory;
    
    // Email configuration (should be in communication service)
    private static final String SMTP_HOST = "smtp.acme.com";
    private static final String EMAIL_FROM = "noreply@acme.com";
    
    // Business rules hardcoded (should be in domain layer)
    private static final BigDecimal TAX_RATE = new BigDecimal("0.08");
    private static final int MAX_ORDER_ITEMS = 50;
    private static final int PASSWORD_MIN_LENGTH = 8;
    
    // Circular dependency problem - references other services that reference this utility
    @Autowired
    private OrderService orderService;
    
    @Autowired
    private CustomerService customerService;
    
    // ==================== DATABASE UTILITIES ====================
    
    /**
     * Generic database query method - bypasses ORM layer
     * This creates tight coupling to database implementation
     */
    public List<Map<String, Object>> executeRawQuery(String sql, Object... params) {
        logger.info("Executing raw SQL: " + sql);
        Session session = sessionFactory.getCurrentSession();
        try {
            Query query = session.createSQLQuery(sql);
            for (int i = 0; i < params.length; i++) {
                query.setParameter(i, params[i]);
            }
            return query.list();
        } catch (Exception e) {
            logger.error("Database query failed", e);
            throw new RuntimeException("Database error", e);
        }
    }
    
    /**
     * Database connection pooling management
     */
    public void optimizeConnectionPool() {
        // Hard-coded database optimization logic
        executeRawQuery("SET SESSION query_cache_size = 1048576");
        executeRawQuery("SET SESSION sort_buffer_size = 2097152");
    }
    
    // ==================== ORDER PROCESSING UTILITIES ====================
    
    /**
     * Calculate order total with tax - business logic mixed with utility
     */
    public BigDecimal calculateOrderTotal(Long orderId) {
        try {
            // Direct database access instead of using domain objects
            List<Map<String, Object>> items = executeRawQuery(
                "SELECT price, quantity FROM order_items WHERE order_id = ?", orderId);
            
            BigDecimal subtotal = BigDecimal.ZERO;
            for (Map<String, Object> item : items) {
                BigDecimal price = (BigDecimal) item.get("price");
                Integer quantity = (Integer) item.get("quantity");
                subtotal = subtotal.add(price.multiply(new BigDecimal(quantity)));
            }
            
            // Tax calculation with hardcoded business rules
            BigDecimal tax = subtotal.multiply(TAX_RATE);
            BigDecimal total = subtotal.add(tax);
            
            // Side effect - updates database directly
            executeRawQuery("UPDATE orders SET total_amount = ? WHERE id = ?", total, orderId);
            
            return total;
        } catch (Exception e) {
            logger.error("Order calculation failed for order: " + orderId, e);
            return BigDecimal.ZERO;
        }
    }
    
    /**
     * Validate order data - mixed validation and business logic
     */
    public boolean validateOrder(Long orderId) {
        Map<String, Object> order = executeRawQuery(
            "SELECT customer_id, status, item_count FROM orders WHERE id = ?", orderId).get(0);
        
        // Customer validation
        Long customerId = (Long) order.get("customer_id");
        if (!isValidCustomer(customerId)) {
            return false;
        }
        
        // Business rule validation
        Integer itemCount = (Integer) order.get("item_count");
        if (itemCount > MAX_ORDER_ITEMS) {
            logger.warn("Order exceeds maximum items: " + itemCount);
            return false;
        }
        
        // Status validation
        String status = (String) order.get("status");
        return Arrays.asList("PENDING", "CONFIRMED", "SHIPPED").contains(status);
    }
    
    // ==================== CUSTOMER UTILITIES ====================
    
    /**
     * Customer validation with direct database access
     */
    public boolean isValidCustomer(Long customerId) {
        if (customerId == null) return false;
        
        List<Map<String, Object>> customers = executeRawQuery(
            "SELECT status, email FROM customers WHERE id = ?", customerId);
        
        if (customers.isEmpty()) return false;
        
        Map<String, Object> customer = customers.get(0);
        String status = (String) customer.get("status");
        String email = (String) customer.get("email");
        
        return "ACTIVE".equals(status) && isValidEmail(email);
    }
    
    /**
     * Email validation utility
     */
    public boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) return false;
        
        Pattern emailPattern = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
        return emailPattern.matcher(email).matches();
    }
    
    /**
     * Password hashing and validation
     */
    public String hashPassword(String password) {
        try {
            if (password.length() < PASSWORD_MIN_LENGTH) {
                throw new IllegalArgumentException("Password too short");
            }
            
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes("UTF-8"));
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            logger.error("Password hashing failed", e);
            return null;
        }
    }
    
    // ==================== EMAIL UTILITIES ====================
    
    /**
     * Send email notification - should be separate service
     */
    public void sendOrderConfirmationEmail(Long orderId) {
        try {
            // Get order details
            Map<String, Object> order = executeRawQuery(
                "SELECT customer_id, total_amount FROM orders WHERE id = ?", orderId).get(0);
            
            Long customerId = (Long) order.get("customer_id");
            BigDecimal total = (BigDecimal) order.get("total_amount");
            
            // Get customer email
            Map<String, Object> customer = executeRawQuery(
                "SELECT email, first_name FROM customers WHERE id = ?", customerId).get(0);
            
            String email = (String) customer.get("email");
            String firstName = (String) customer.get("first_name");
            
            // Create email content
            String subject = "Order Confirmation #" + orderId;
            String body = String.format(
                "Dear %s,\\n\\nYour order #%d has been confirmed.\\nTotal: $%.2f\\n\\nThank you!",
                firstName, orderId, total);
            
            // Send email (simplified - real implementation would use JavaMail)
            logger.info("Sending email to " + email + ": " + subject);
            
        } catch (Exception e) {
            logger.error("Failed to send order confirmation email", e);
        }
    }
    
    // ==================== REPORTING UTILITIES ====================
    
    /**
     * Generate sales report - should be in reporting service
     */
    public Map<String, Object> generateSalesReport(Date startDate, Date endDate) {
        Map<String, Object> report = new HashMap<>();
        
        try {
            // Total sales
            List<Map<String, Object>> salesData = executeRawQuery(
                "SELECT SUM(total_amount) as total_sales, COUNT(*) as order_count " +
                "FROM orders WHERE created_date BETWEEN ? AND ? AND status = 'COMPLETED'",
                startDate, endDate);
            
            report.put("totalSales", salesData.get(0).get("total_sales"));
            report.put("orderCount", salesData.get(0).get("order_count"));
            
            // Top customers
            List<Map<String, Object>> topCustomers = executeRawQuery(
                "SELECT c.first_name, c.last_name, SUM(o.total_amount) as total " +
                "FROM customers c JOIN orders o ON c.id = o.customer_id " +
                "WHERE o.created_date BETWEEN ? AND ? " +
                "GROUP BY c.id ORDER BY total DESC LIMIT 10",
                startDate, endDate);
            
            report.put("topCustomers", topCustomers);
            
            // Product performance
            List<Map<String, Object>> topProducts = executeRawQuery(
                "SELECT p.name, SUM(oi.quantity) as total_sold " +
                "FROM products p JOIN order_items oi ON p.id = oi.product_id " +
                "JOIN orders o ON oi.order_id = o.id " +
                "WHERE o.created_date BETWEEN ? AND ? " +
                "GROUP BY p.id ORDER BY total_sold DESC LIMIT 10",
                startDate, endDate);
            
            report.put("topProducts", topProducts);
            
        } catch (Exception e) {
            logger.error("Report generation failed", e);
            report.put("error", "Report generation failed");
        }
        
        return report;
    }
    
    // ==================== SESSION UTILITIES ====================
    
    /**
     * Session management utilities - should be in web layer
     */
    public void storeUserSession(HttpServletRequest request, Long customerId) {
        HttpSession session = request.getSession();
        session.setAttribute("customerId", customerId);
        session.setAttribute("loginTime", new Date());
        
        // Update last login in database
        executeRawQuery("UPDATE customers SET last_login = NOW() WHERE id = ?", customerId);
    }
    
    /**
     * Get current user from session
     */
    public Long getCurrentCustomerId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            return (Long) session.getAttribute("customerId");
        }
        return null;
    }
    
    // ==================== FILE UTILITIES ====================
    
    /**
     * File upload handling - should be separate service
     */
    public String saveUploadedFile(byte[] fileData, String fileName) {
        try {
            String uploadDir = "/opt/acme/uploads/";
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String newFileName = timestamp + "_" + fileName;
            String filePath = uploadDir + newFileName;
            
            FileOutputStream fos = new FileOutputStream(filePath);
            fos.write(fileData);
            fos.close();
            
            return filePath;
        } catch (Exception e) {
            logger.error("File upload failed", e);
            return null;
        }
    }
    
    // ==================== CONFIGURATION UTILITIES ====================
    
    /**
     * Application configuration management
     */
    public String getConfigValue(String key) {
        Map<String, String> config = new HashMap<>();
        config.put("max.upload.size", "10485760"); // 10MB
        config.put("session.timeout", "3600"); // 1 hour
        config.put("email.enabled", "true");
        config.put("debug.mode", "false");
        
        return config.get(key);
    }
    
    // ==================== CACHE UTILITIES ====================
    
    private static Map<String, Object> applicationCache = new HashMap<>();
    
    /**
     * Simple caching mechanism - should use proper cache framework
     */
    public void cacheValue(String key, Object value) {
        applicationCache.put(key, value);
    }
    
    public Object getCachedValue(String key) {
        return applicationCache.get(key);
    }
    
    public void clearCache() {
        applicationCache.clear();
    }
    
    // ==================== AUDIT UTILITIES ====================
    
    /**
     * Audit logging - should be aspect-oriented
     */
    public void logUserAction(Long customerId, String action, String details) {
        try {
            executeRawQuery(
                "INSERT INTO audit_log (customer_id, action, details, timestamp) VALUES (?, ?, ?, NOW())",
                customerId, action, details);
        } catch (Exception e) {
            logger.error("Audit logging failed", e);
        }
    }
    
    // ==================== INTEGRATION UTILITIES ====================
    
    /**
     * External API integration - should be separate service
     */
    public boolean updateInventory(Long productId, Integer quantity) {
        try {
            // Simulate external inventory system call
            logger.info("Updating inventory for product " + productId + " quantity: " + quantity);
            
            // Direct database update instead of proper API call
            executeRawQuery(
                "UPDATE products SET inventory_count = inventory_count - ? WHERE id = ?",
                quantity, productId);
            
            return true;
        } catch (Exception e) {
            logger.error("Inventory update failed", e);
            return false;
        }
    }
    
    /**
     * Payment processing gateway integration
     */
    public boolean processPayment(BigDecimal amount, String cardNumber, String cvv) {
        try {
            // Simulate payment processing (insecure - logs sensitive data)
            logger.info("Processing payment: $" + amount + " Card: " + cardNumber.substring(0, 4) + "****");
            
            // Mock payment validation
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                return false;
            }
            
            // Simulate external payment API call
            Thread.sleep(2000); // Blocking operation in utility class
            
            return true;
        } catch (Exception e) {
            logger.error("Payment processing failed", e);
            return false;
        }
    }
}