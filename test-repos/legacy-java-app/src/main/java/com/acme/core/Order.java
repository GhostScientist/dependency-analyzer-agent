package com.acme.core;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Order Entity - Anemic domain model (anti-pattern)
 * 
 * This is a classic example of an anemic domain model where
 * the entity contains only getters/setters with no business logic.
 * All business operations are handled in service layers.
 */
public class Order {
    private Long id;
    private Long customerId;
    private String status;
    private BigDecimal totalAmount;
    private Date createdDate;
    private Date updatedDate;
    private Date shippedDate;
    private String trackingNumber;
    
    // Anemic model - only getters and setters, no business logic
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    
    public Date getCreatedDate() { return createdDate; }
    public void setCreatedDate(Date createdDate) { this.createdDate = createdDate; }
    
    public Date getUpdatedDate() { return updatedDate; }
    public void setUpdatedDate(Date updatedDate) { this.updatedDate = updatedDate; }
    
    public Date getShippedDate() { return shippedDate; }
    public void setShippedDate(Date shippedDate) { this.shippedDate = shippedDate; }
    
    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
}