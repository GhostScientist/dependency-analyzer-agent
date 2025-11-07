package com.acme.config;

import com.acme.utils.ApplicationUtility;
import org.springframework.beans.factory.annotation.*;
import org.springframework.context.annotation.*;
import org.springframework.orm.hibernate4.LocalSessionFactoryBean;
import org.springframework.orm.hibernate4.HibernateTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import javax.sql.DataSource;
import java.util.Properties;

/**
 * DatabaseConfiguration - Configuration class with tight coupling
 * 
 * This configuration demonstrates legacy Spring configuration patterns
 * that create tight coupling and make testing difficult.
 */
@Configuration
@EnableTransactionManagement
public class DatabaseConfiguration {
    
    // Direct dependency on utility class in configuration
    @Autowired
    private ApplicationUtility applicationUtility;
    
    @Bean
    public DataSource dataSource() {
        // Hard-coded database configuration
        org.apache.commons.dbcp.BasicDataSource dataSource = new org.apache.commons.dbcp.BasicDataSource();
        dataSource.setDriverClassName("com.mysql.jdbc.Driver");
        dataSource.setUrl("jdbc:mysql://localhost:3306/acme_commerce");
        dataSource.setUsername("acme_user");
        dataSource.setPassword("acme_password123");
        
        // Hard-coded connection pool settings
        dataSource.setInitialSize(5);
        dataSource.setMaxActive(50);
        dataSource.setMaxIdle(10);
        dataSource.setMinIdle(5);
        
        return dataSource;
    }
    
    @Bean
    public LocalSessionFactoryBean sessionFactory() {
        LocalSessionFactoryBean sessionFactory = new LocalSessionFactoryBean();
        sessionFactory.setDataSource(dataSource());
        sessionFactory.setPackagesToScan("com.acme.core");
        sessionFactory.setHibernateProperties(hibernateProperties());
        
        return sessionFactory;
    }
    
    private Properties hibernateProperties() {
        Properties properties = new Properties();
        properties.put("hibernate.dialect", "org.hibernate.dialect.MySQL5Dialect");
        properties.put("hibernate.show_sql", "true");
        properties.put("hibernate.format_sql", "true");
        properties.put("hibernate.hbm2ddl.auto", "update");
        properties.put("hibernate.cache.use_second_level_cache", "false");
        
        return properties;
    }
    
    @Bean
    public HibernateTransactionManager transactionManager() {
        HibernateTransactionManager txManager = new HibernateTransactionManager();
        txManager.setSessionFactory(sessionFactory().getObject());
        return txManager;
    }
}