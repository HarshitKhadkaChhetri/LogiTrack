package com.logistics.service;

import com.logistics.dto.CustomerDto;
import com.logistics.entity.Customer;
import com.logistics.exception.BusinessRuleException;
import com.logistics.exception.DuplicateResourceException;
import com.logistics.exception.ResourceNotFoundException;
import com.logistics.repository.CustomerRepository;
import com.logistics.repository.ShipmentRepository;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final ShipmentRepository shipmentRepository;

    public CustomerService(CustomerRepository customerRepository, ShipmentRepository shipmentRepository) {
        this.customerRepository = customerRepository;
        this.shipmentRepository = shipmentRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerDto.Response> findAll() {
        return customerRepository.findAll(Sort.by("customerId")).stream()
                .map(CustomerDto.Response::from).toList();
    }

    @Transactional(readOnly = true)
    public CustomerDto.Response findById(Long id) {
        return CustomerDto.Response.from(getEntity(id));
    }

    @Transactional
    public CustomerDto.Response create(CustomerDto.Request request) {
        String code = request.customerCode().trim();
        if (customerRepository.existsByCustomerCode(code)) {
            throw new DuplicateResourceException("Customer code '" + code + "' already exists");
        }
        Customer customer = new Customer();
        apply(customer, request, code);
        return CustomerDto.Response.from(customerRepository.save(customer));
    }

    @Transactional
    public CustomerDto.Response update(Long id, CustomerDto.Request request) {
        Customer customer = getEntity(id);
        String code = request.customerCode().trim();
        if (customerRepository.existsByCustomerCodeAndCustomerIdNot(code, id)) {
            throw new DuplicateResourceException("Customer code '" + code + "' already exists");
        }
        apply(customer, request, code);
        return CustomerDto.Response.from(customerRepository.save(customer));
    }

    @Transactional
    public void delete(Long id) {
        Customer customer = getEntity(id);
        if (shipmentRepository.existsByCustomerCustomerId(id)) {
            throw new BusinessRuleException(
                    "Customer " + customer.getCustomerCode() + " cannot be deleted because shipments reference it");
        }
        customerRepository.delete(customer);
    }

    private Customer getEntity(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id " + id));
    }

    private void apply(Customer customer, CustomerDto.Request r, String code) {
        customer.setCustomerCode(code);
        customer.setName(r.name().trim());
        customer.setPhone(r.phone().trim());
        customer.setEmail(r.email().trim());
        customer.setCustomerType(r.customerType());
    }
}
