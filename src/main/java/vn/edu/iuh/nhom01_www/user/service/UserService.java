package vn.edu.iuh.nhom01_www.user.service;

import vn.edu.iuh.nhom01_www.user.dto.StaffRequest;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;

import java.util.List;
import java.util.UUID;

public interface UserService {
    List<Staff> getAllStaffs();
    Staff createStaff(StaffRequest request);
    Staff updateStaff(UUID id, StaffRequest request);
    Staff updateStaffStatus(UUID id, String status);
    Staff resetStaffPassword(UUID id);

    List<Customer> getAllCustomers();
    Customer updateCustomerStatus(UUID id, String status);
    Customer resetCustomerPassword(UUID id);

    Object getProfile(String email);
    Object updateProfile(String email, vn.edu.iuh.nhom01_www.user.dto.UpdateProfileRequest request);
    Object updatePassword(String email, vn.edu.iuh.nhom01_www.user.dto.UpdatePasswordRequest request);

    Object getRevenueStatistics();
}
