package com.swift.migrationtool.repository.target;


import com.swift.migrationtool.entity.target.TargetCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface TargetCustomerRepository extends JpaRepository<TargetCustomer, Long> {

    @Query("SELECT COUNT(c) FROM TargetCustomer c")
    long countAllCustomers();

    @Modifying
    @Transactional
    @Query("DELETE FROM TargetCustomer")
    void deleteAllCustomers();
}