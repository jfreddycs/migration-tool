package com.swift.migrationtool.repository.source;


import com.swift.migrationtool.entity.source.SourceCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SourceCustomerRepository extends JpaRepository<SourceCustomer, Long> {

    @Query("SELECT c FROM SourceCustomer c ORDER BY c.customerId")
    List<SourceCustomer> findAllOrderedById();

    @Query("SELECT COUNT(c) FROM SourceCustomer c")
    long countAllCustomers();
}