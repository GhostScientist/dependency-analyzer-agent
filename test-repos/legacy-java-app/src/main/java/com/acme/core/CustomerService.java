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
 * CustomerService - Part of circular dependency with OrderService
 * 
 * This service manages customer operations but creates tight coupling
 * by calling OrderService methods, while OrderService also calls this service.
 * This circular dependency makes testing difficult and violates dependency
 * inversion principle.
 * 
 * Modern .NET solution would use:
 * - Domain events to decouple services
 * - Interfaces with dependency injection
 * - Separate command/query responsibilities
 */
@Service
@Transactional
public class CustomerService {
    
    private static final Logger logger = Logger.getLogger(CustomerService.class);
    
    // Direct dependency on data layer
    @Autowired
    private CustomerRepository customerRepository;
    
    // Circular dependency problem - OrderService also depends on CustomerService
    @Autowired
    private OrderService orderService;
    
    // God class dependency
    @Autowired
    private ApplicationUtility applicationUtility;
    
    /**
     * Customer registration with complex business logic
     */
    public Long registerCustomer(String firstName, String lastName, String email, String password) {
        logger.info("Registering new customer: " + email);
        
        try {
            // Validate email using god class
            if (!applicationUtility.isValidEmail(email)) {
                throw new IllegalArgumentException("Invalid email format");
            }
            
            // Check for duplicate email
            if (customerRepository.findByEmail(email) != null) {
                throw new IllegalArgumentException("Email already registered");
            }
            
            // Hash password using god class
            String hashedPassword = applicationUtility.hashPassword(password);
            if (hashedPassword == null) {
                throw new RuntimeException("Password hashing failed");
            }
            
            // Create customer entity
            Customer customer = new Customer();
            customer.setFirstName(firstName);
            customer.setLastName(lastName);
            customer.setEmail(email);
            customer.setPasswordHash(hashedPassword);
            customer.setStatus("ACTIVE");
            customer.setRegistrationDate(new Date());
            customer.setTotalSpent(BigDecimal.ZERO);
            customer.setOrderCount(0);
            
            // Save customer
            Long customerId = customerRepository.save(customer);
            
            // Send welcome email using god class
            applicationUtility.sendWelcomeEmail(customerId);
            
            // Audit trail
            applicationUtility.logUserAction(customerId, "CUSTOMER_REGISTERED", "Email: " + email);
            
            logger.info("Customer registered successfully: " + customerId);
            return customerId;
            
        } catch (Exception e) {
            logger.error("Customer registration failed: " + email, e);
            throw new RuntimeException("Registration failed", e);
        }
    }
    
    /**
     * Check if customer is eligible for orders - called by OrderService (circular dependency)
     */
    public boolean isCustomerEligible(Long customerId) {
        logger.info("Checking customer eligibility: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer == null) {
                return false;
            }
            
            // Business rules for eligibility
            if (!"ACTIVE".equals(customer.getStatus())) {
                return false;
            }
            
            // Check if customer has unpaid orders using circular dependency
            List<Order> orders = orderService.getCustomerOrders(customerId);
            for (Order order : orders) {
                if ("PENDING_PAYMENT".equals(order.getStatus())) {
                    logger.warn("Customer has unpaid orders: " + customerId);
                    return false;
                }
            }
            
            return true;
            
        } catch (Exception e) {
            logger.error("Customer eligibility check failed: " + customerId, e);
            return false;
        }
    }
    
    /**
     * Update customer order count - called by OrderService (circular dependency)
     */
    public void incrementCustomerOrderCount(Long customerId) {
        logger.info("Incrementing order count for customer: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                customer.setOrderCount(customer.getOrderCount() + 1);
                customerRepository.update(customer);
                
                // Check for loyalty tier upgrade
                checkLoyaltyTierUpgrade(customerId);
            }
        } catch (Exception e) {
            logger.error("Failed to increment order count: " + customerId, e);
        }
    }
    
    /**
     * Update customer total spent - called by OrderService (circular dependency)
     */
    public void updateCustomerTotalSpent(Long customerId, BigDecimal amount) {
        logger.info("Updating total spent for customer: " + customerId + " Amount: " + amount);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                BigDecimal newTotal = customer.getTotalSpent().add(amount);
                customer.setTotalSpent(newTotal);
                customer.setLastOrderDate(new Date());
                customerRepository.update(customer);
                
                // Check for loyalty rewards
                processLoyaltyRewards(customerId, amount);
            }
        } catch (Exception e) {
            logger.error("Failed to update customer total spent: " + customerId, e);
        }
    }
    
    /**
     * Record customer payment - called by OrderService (circular dependency)
     */
    public void recordCustomerPayment(Long customerId, BigDecimal amount) {
        logger.info("Recording payment for customer: " + customerId + " Amount: " + amount);
        
        try {
            // Update payment history
            CustomerPayment payment = new CustomerPayment();
            payment.setCustomerId(customerId);
            payment.setAmount(amount);
            payment.setPaymentDate(new Date());
            customerRepository.savePayment(payment);
            
            // Update customer credit score based on payment history
            updateCustomerCreditScore(customerId);
            
            // Audit trail
            applicationUtility.logUserAction(customerId, "PAYMENT_RECORDED", "Amount: " + amount);
            
        } catch (Exception e) {
            logger.error("Failed to record customer payment: " + customerId, e);
        }
    }
    
    /**
     * Check if customer exists - called by OrderService
     */
    public boolean customerExists(Long customerId) {
        try {
            return customerRepository.findById(customerId) != null;
        } catch (Exception e) {
            logger.error("Customer existence check failed: " + customerId, e);
            return false;
        }
    }
    
    /**
     * Customer notification methods - called by OrderService
     */
    public void notifyCustomerOrderCancelled(Long customerId, Long orderId, String reason) {
        logger.info("Notifying customer of order cancellation: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                // Send cancellation email using god class
                applicationUtility.sendOrderCancellationEmail(orderId, customer.getEmail(), reason);
            }
        } catch (Exception e) {
            logger.error("Failed to notify customer of cancellation: " + customerId, e);
        }
    }
    
    public void notifyCustomerOrderShipped(Long customerId, Long orderId, String trackingNumber) {
        logger.info("Notifying customer of order shipment: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                // Send shipping notification using god class
                applicationUtility.sendShippingNotificationEmail(orderId, customer.getEmail(), trackingNumber);
            }
        } catch (Exception e) {
            logger.error("Failed to notify customer of shipment: " + customerId, e);
        }
    }
    
    /**
     * Get customer profile with order history - creates circular dependency
     */
    public CustomerProfile getCustomerProfile(Long customerId) {
        logger.info("Retrieving customer profile: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer == null) {
                throw new IllegalArgumentException("Customer not found: " + customerId);
            }
            
            CustomerProfile profile = new CustomerProfile();
            profile.setCustomer(customer);
            
            // Get order history using circular dependency
            List<Order> orders = orderService.getCustomerOrders(customerId);
            profile.setOrderHistory(orders);
            
            // Calculate statistics
            profile.setTotalOrders(orders.size());
            profile.setAverageOrderValue(calculateAverageOrderValue(orders));
            profile.setLastOrderDate(getLastOrderDate(orders));
            
            return profile;
            
        } catch (Exception e) {
            logger.error("Failed to retrieve customer profile: " + customerId, e);
            throw new RuntimeException("Profile retrieval failed", e);
        }
    }
    
    /**
     * Customer login authentication
     */
    public Long authenticateCustomer(String email, String password) {
        logger.info("Authenticating customer: " + email);
        
        try {
            Customer customer = customerRepository.findByEmail(email);
            if (customer == null) {
                logger.warn("Customer not found: " + email);
                return null;
            }
            
            // Hash provided password and compare
            String hashedPassword = applicationUtility.hashPassword(password);
            if (!customer.getPasswordHash().equals(hashedPassword)) {
                logger.warn("Invalid password for customer: " + email);
                return null;
            }
            
            // Update last login
            customer.setLastLoginDate(new Date());
            customerRepository.update(customer);
            
            // Audit trail
            applicationUtility.logUserAction(customer.getId(), "CUSTOMER_LOGIN", "Email: " + email);
            
            return customer.getId();
            
        } catch (Exception e) {
            logger.error("Customer authentication failed: " + email, e);
            return null;
        }
    }
    
    /**
     * Update customer profile
     */
    public void updateCustomerProfile(Long customerId, String firstName, String lastName, String phone) {
        logger.info("Updating customer profile: " + customerId);
        
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer == null) {
                throw new IllegalArgumentException("Customer not found: " + customerId);
            }
            
            customer.setFirstName(firstName);
            customer.setLastName(lastName);
            customer.setPhone(phone);
            customer.setUpdatedDate(new Date());
            
            customerRepository.update(customer);
            
            // Audit trail
            applicationUtility.logUserAction(customerId, "PROFILE_UPDATED", "Name: " + firstName + " " + lastName);
            
        } catch (Exception e) {
            logger.error("Customer profile update failed: " + customerId, e);
            throw new RuntimeException("Profile update failed", e);
        }
    }
    
    /**
     * Private helper methods with business logic
     */
    private void checkLoyaltyTierUpgrade(Long customerId) {
        try {
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                int orderCount = customer.getOrderCount();
                String currentTier = customer.getLoyaltyTier();
                
                String newTier = null;
                if (orderCount >= 50 && !"PLATINUM".equals(currentTier)) {
                    newTier = "PLATINUM";
                } else if (orderCount >= 20 && !"GOLD".equals(currentTier) && !"PLATINUM".equals(currentTier)) {
                    newTier = "GOLD";
                } else if (orderCount >= 5 && "BRONZE".equals(currentTier)) {
                    newTier = "SILVER";
                }
                
                if (newTier != null) {
                    customer.setLoyaltyTier(newTier);
                    customerRepository.update(customer);
                    
                    // Send tier upgrade notification
                    applicationUtility.sendLoyaltyUpgradeEmail(customerId, newTier);
                }
            }
        } catch (Exception e) {
            logger.error("Loyalty tier check failed: " + customerId, e);
        }
    }
    
    private void processLoyaltyRewards(Long customerId, BigDecimal amount) {
        try {
            // Calculate reward points (1 point per dollar)
            int points = amount.intValue();
            
            CustomerReward reward = new CustomerReward();
            reward.setCustomerId(customerId);
            reward.setPoints(points);
            reward.setEarnedDate(new Date());
            reward.setDescription("Purchase reward");
            
            customerRepository.saveReward(reward);
            
        } catch (Exception e) {
            logger.error("Loyalty rewards processing failed: " + customerId, e);
        }
    }
    
    private void updateCustomerCreditScore(Long customerId) {
        try {
            // Simple credit score calculation based on payment history
            List<CustomerPayment> payments = customerRepository.getPaymentHistory(customerId);
            
            int score = 500; // Base score
            score += Math.min(payments.size() * 10, 300); // Up to 300 points for payment history
            
            Customer customer = customerRepository.findById(customerId);
            if (customer != null) {
                customer.setCreditScore(score);
                customerRepository.update(customer);
            }
            
        } catch (Exception e) {
            logger.error("Credit score update failed: " + customerId, e);
        }
    }
    
    private BigDecimal calculateAverageOrderValue(List<Order> orders) {
        if (orders.isEmpty()) {
            return BigDecimal.ZERO;
        }
        
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            total = total.add(order.getTotalAmount());
        }
        
        return total.divide(new BigDecimal(orders.size()), 2, BigDecimal.ROUND_HALF_UP);
    }
    
    private Date getLastOrderDate(List<Order> orders) {
        Date lastOrderDate = null;
        for (Order order : orders) {
            if (lastOrderDate == null || order.getCreatedDate().after(lastOrderDate)) {
                lastOrderDate = order.getCreatedDate();
            }
        }
        return lastOrderDate;
    }
}