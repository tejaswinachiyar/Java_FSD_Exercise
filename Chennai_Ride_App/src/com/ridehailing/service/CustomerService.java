package com.ridehailing.service;

import java.util.*;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.common.Location;
public final class CustomerService {
    private final List<Customer> customers=new ArrayList<>();
    public void register(Customer customer){if(customers.stream().anyMatch(c->c.getPhone().equals(customer.getPhone())))throw new IllegalArgumentException("Phone already registered");customers.add(customer);}
    public List<Customer> all(){return List.copyOf(customers);}
    public void relocate(Customer customer,Location location){customer.updateLocation(location);}
}
