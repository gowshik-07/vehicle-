package com.driveon.repository;

import com.driveon.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByEmailIgnoreCase(String email);
    boolean existsByDrivingLicenseIgnoreCase(String drivingLicense);

    @Query("SELECT c FROM Customer c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(c.email) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(c.drivingLicense) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR c.phone LIKE CONCAT('%', :q, '%')")
    List<Customer> searchCustomers(@Param("q") String query);
}
