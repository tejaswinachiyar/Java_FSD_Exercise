package com.training.employeemanagement.repository;
import com.training.employeemanagement.model.Employee;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface EmployeeRepository extends MongoRepository<Employee, Integer> {}
