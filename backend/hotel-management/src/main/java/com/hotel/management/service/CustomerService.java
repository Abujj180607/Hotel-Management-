package com.hotel.management.service;

import com.hotel.management.dto.CustomerRequest;
import com.hotel.management.dto.CustomerResponse;
import java.util.List;

public interface CustomerService {

	CustomerResponse createCustomer(CustomerRequest request);

	CustomerResponse getCustomerById(Long id);

	CustomerResponse getCustomerByEmailAndPhone(String email, String phone);

	List<CustomerResponse> getAllCustomers();

	CustomerResponse updateCustomer(Long id, CustomerRequest request);

	void deleteCustomer(Long id);
}
