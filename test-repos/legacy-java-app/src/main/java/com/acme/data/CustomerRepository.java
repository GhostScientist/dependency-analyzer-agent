package com.acme.data;

import com.acme.core.*;
import com.acme.utils.ApplicationUtility;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Repository;
import org.hibernate.*;
import org.apache.log4j.Logger;
import java.util.*;

/**
 * CustomerRepository - Another data layer class with business logic violations
 */
@Repository
public class CustomerRepository {
    
    private static final Logger logger = Logger.getLogger(CustomerRepository.class);
    
    @Autowired
    private SessionFactory sessionFactory;
    
    @Autowired
    private ApplicationUtility applicationUtility;
    
    public Long save(Customer customer) {
        logger.info("Saving customer: " + customer.getEmail());
        Session session = sessionFactory.getCurrentSession();
        return (Long) session.save(customer);
    }
    
    public Customer findById(Long customerId) {
        Session session = sessionFactory.getCurrentSession();
        return (Customer) session.get(Customer.class, customerId);
    }
    
    public Customer findByEmail(String email) {
        Session session = sessionFactory.getCurrentSession();
        return (Customer) session.createQuery("FROM Customer WHERE email = :email")
                .setParameter("email", email)
                .uniqueResult();
    }
    
    public void update(Customer customer) {
        Session session = sessionFactory.getCurrentSession();
        session.update(customer);
    }
    
    public void savePayment(CustomerPayment payment) {
        Session session = sessionFactory.getCurrentSession();
        session.save(payment);
    }
    
    public void saveReward(CustomerReward reward) {
        Session session = sessionFactory.getCurrentSession();
        session.save(reward);
    }
    
    public List<CustomerPayment> getPaymentHistory(Long customerId) {
        Session session = sessionFactory.getCurrentSession();
        return session.createQuery("FROM CustomerPayment WHERE customerId = :customerId ORDER BY paymentDate DESC")
                .setParameter("customerId", customerId)
                .list();
    }
}