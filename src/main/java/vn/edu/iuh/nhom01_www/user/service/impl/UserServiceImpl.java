package vn.edu.iuh.nhom01_www.user.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import vn.edu.iuh.nhom01_www.chatbot.dto.ChatbotRequest;
import vn.edu.iuh.nhom01_www.common.exception.CustomException;
import vn.edu.iuh.nhom01_www.role.model.Role;
import vn.edu.iuh.nhom01_www.role.repository.RoleRepository;
import vn.edu.iuh.nhom01_www.route.dto.RouteRequest;
import vn.edu.iuh.nhom01_www.route.model.Route;
import vn.edu.iuh.nhom01_www.user.dto.LoginRequest;
import vn.edu.iuh.nhom01_www.user.dto.RegisterRequest;
import vn.edu.iuh.nhom01_www.user.dto.StaffRequest;
import vn.edu.iuh.nhom01_www.user.dto.VerifyOtpRequest;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;
import vn.edu.iuh.nhom01_www.user.repository.CustomerRepository;
import vn.edu.iuh.nhom01_www.user.repository.StaffRepository;
import vn.edu.iuh.nhom01_www.user.service.UserService;
import vn.edu.iuh.nhom01_www.booking.repository.BookingRepository;
import vn.edu.iuh.nhom01_www.cancelrequest.repository.CancellationFinancialRecordRepository;
import vn.edu.iuh.nhom01_www.trip.repository.TripRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.HashMap;
import vn.edu.iuh.nhom01_www.vehicle.dto.VehicleRequest;
import vn.edu.iuh.nhom01_www.vehicle.model.Vehicle;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final StaffRepository staffRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final BookingRepository bookingRepository;
    private final TripRepository tripRepository;
    private final CancellationFinancialRecordRepository cancellationFinancialRecordRepository;

    @Override
    public Object register(RegisterRequest request) { return null; }

    @Override
    public Object verifyOtp(VerifyOtpRequest request) { return null; }

    @Override
    public String login(LoginRequest request) { return "jwt-token"; }

    @Override
    public List<Staff> getAllStaffs() {
        return staffRepository.findAll();
    }

    @Override
    @Transactional
    public Staff createStaff(StaffRequest request) {
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        if (normalizedEmail.isEmpty()) {
            throw new CustomException("Email không được để trống!", HttpStatus.BAD_REQUEST);
        }
        if (staffRepository.findByEmailIgnoreCase(normalizedEmail) != null
                || customerRepository.findByEmail(normalizedEmail) != null) {
            throw new CustomException("Email này đã được sử dụng trong hệ thống!", HttpStatus.BAD_REQUEST);
        }
        Role role = null;
        if (request.getRoleId() != null) {
            role = roleRepository.findById(request.getRoleId()).orElse(null);
        }
        if (role == null || "ROLE_CUSTOMER".equalsIgnoreCase(role.getName())) {
            role = roleRepository.findByName("ROLE_STAFF").orElse(null);
        }

        String staffCode = request.getStaffCode();
        if (staffCode == null || staffCode.trim().isEmpty()) {
            staffCode = "NV" + (System.currentTimeMillis() % 100000);
        }

        Staff staff = Staff.builder()
                .email(normalizedEmail)
                .fullName(request.getFullName() != null ? request.getFullName().trim() : "")
                .password(passwordEncoder.encode("Vexe@123"))
                .staffCode(staffCode)
                .position(request.getPosition())
                .workStation(request.getWorkStation())
                .role(role)
                .permissions(request.getPermissions() != null ? request.getPermissions() : new java.util.ArrayList<>())
                .hireDate(LocalDate.now())
                .status("ACTIVE")
                .build();
        return staffRepository.save(staff);
    }

    @Override
    @Transactional
    public Staff updateStaff(UUID id, StaffRequest request) {
        Staff staff = staffRepository.findById(id)
                .orElseThrow(() -> new CustomException("Staff not found", HttpStatus.NOT_FOUND));
        
        if (request.getRoleId() != null) {
            Role role = roleRepository.findById(request.getRoleId())
                    .orElseThrow(() -> new CustomException("Role not found", HttpStatus.NOT_FOUND));
            staff.setRole(role);
        }
        
        if (request.getFullName() != null) staff.setFullName(request.getFullName());
        if (request.getPosition() != null) staff.setPosition(request.getPosition());
        if (request.getWorkStation() != null) staff.setWorkStation(request.getWorkStation());
        if (request.getPassword() != null && !request.getPassword().isEmpty()) {
            staff.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        if (request.getPermissions() != null) {
            staff.setPermissions(request.getPermissions());
        }
        
        return staffRepository.save(staff);
    }

    @Override
    @Transactional
    public Staff updateStaffStatus(UUID id, String status) {
        Staff staff = staffRepository.findById(id)
                .orElseThrow(() -> new CustomException("Staff not found", HttpStatus.NOT_FOUND));
        staff.setStatus(status);
        return staffRepository.save(staff);
    }

    @Override
    @Transactional
    public Staff resetStaffPassword(UUID id) {
        Staff staff = staffRepository.findById(id)
                .orElseThrow(() -> new CustomException("Staff not found", HttpStatus.NOT_FOUND));
        staff.setPassword(passwordEncoder.encode("Vexe@123"));
        return staffRepository.save(staff);
    }

    @Override
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Override
    @Transactional
    public Customer updateCustomerStatus(UUID id, String status) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomException("Customer not found", HttpStatus.NOT_FOUND));
        customer.setStatus(status);
        return customerRepository.save(customer);
    }

    @Override
    @Transactional
    public Customer resetCustomerPassword(UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new CustomException("Customer not found", HttpStatus.NOT_FOUND));
        customer.setPassword(passwordEncoder.encode("123456"));
        return customerRepository.save(customer);
    }

    @Override
    public Object getProfile(String email) {
        Customer customer = customerRepository.findByEmail(email);
        if (customer != null) return customer;
        Staff staff = staffRepository.findByEmail(email);
        if (staff != null) return staff;
        throw new CustomException("Profile not found", HttpStatus.NOT_FOUND);
    }

    @Override
    @Transactional
    public Object updateProfile(String email, vn.edu.iuh.nhom01_www.user.dto.UpdateProfileRequest request) {
        String cleanFullName = request.getFullName() != null && !request.getFullName().isBlank()
                ? request.getFullName().trim()
                : null;
        String cleanPhone = request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()
                ? request.getPhoneNumber().trim()
                : null;
        String cleanAddress = request.getAddress() != null && !request.getAddress().isBlank()
                ? request.getAddress().trim()
                : null;

        Customer customer = customerRepository.findByEmail(email);
        if (customer != null) {
            if (cleanPhone != null) {
                customerRepository.findByPhoneNumber(cleanPhone)
                        .filter(existing -> !existing.getId().equals(customer.getId()))
                        .ifPresent(existing -> {
                            throw new CustomException("Số điện thoại này đã được sử dụng bởi tài khoản khác!", HttpStatus.BAD_REQUEST);
                        });
            }
            customerRepository.updateProfileByEmail(
                email,
                cleanFullName,
                cleanPhone,
                request.getDateOfBirth(),
                cleanAddress
            );
            return customerRepository.findByEmail(email);
        }

        Staff staff = staffRepository.findByEmail(email);
        if (staff != null) {
            if (cleanPhone != null) {
                staffRepository.findByPhoneNumber(cleanPhone)
                        .filter(existing -> !existing.getId().equals(staff.getId()))
                        .ifPresent(existing -> {
                            throw new CustomException("Số điện thoại này đã được sử dụng bởi nhân viên khác!", HttpStatus.BAD_REQUEST);
                        });
            }
            staffRepository.updateProfileByEmail(
                email,
                cleanFullName,
                cleanPhone,
                request.getDateOfBirth()
            );
            return staffRepository.findByEmail(email);
        }

        throw new CustomException("Không tìm thấy hồ sơ tài khoản!", HttpStatus.NOT_FOUND);
    }

    @Override
    @Transactional
    public Object updatePassword(String email, vn.edu.iuh.nhom01_www.user.dto.UpdatePasswordRequest request) {
        Customer customer = customerRepository.findByEmail(email);
        if (customer != null) {
            if (!passwordEncoder.matches(request.getOldPassword(), customer.getPassword())) {
                throw new CustomException("Mật khẩu hiện tại không chính xác!", HttpStatus.BAD_REQUEST);
            }
            customerRepository.updatePasswordByEmail(email, passwordEncoder.encode(request.getNewPassword()));
            return customerRepository.findByEmail(email);
        }

        Staff staff = staffRepository.findByEmail(email);
        if (staff != null) {
            if (!passwordEncoder.matches(request.getOldPassword(), staff.getPassword())) {
                throw new CustomException("Mật khẩu hiện tại không chính xác!", HttpStatus.BAD_REQUEST);
            }
            staffRepository.updatePasswordByEmail(email, passwordEncoder.encode(request.getNewPassword()));
            return staffRepository.findByEmail(email);
        }

        throw new CustomException("Không tìm thấy tài khoản!", HttpStatus.NOT_FOUND);
    }

    @Override
    public Object getRevenueStatistics() {
        BigDecimal ticketRevenue = bookingRepository.sumPaidAndPartialBookingTotals()
                .subtract(bookingRepository.sumCancelledTicketsInPartialBookings());
        BigDecimal cancellationFees = cancellationFinancialRecordRepository.sumFees();
        Map<String, Object> cancellationByBooking = new HashMap<>();
        for (Object[] row : cancellationFinancialRecordRepository.summarizeByBooking()) {
            int minPercent = ((Number) row[3]).intValue();
            int maxPercent = ((Number) row[4]).intValue();
            Map<String, Object> details = new HashMap<>();
            details.put("feeAmount", row[1]);
            details.put("refundAmount", row[2]);
            if (minPercent == maxPercent) details.put("feePercent", minPercent);
            cancellationByBooking.put(row[0].toString(), details);
        }
        return Map.of("totalRevenue", ticketRevenue.add(cancellationFees),
                "ticketRevenue", ticketRevenue,
                "cancellationFees", cancellationFees,
                "simulatedRefunds", cancellationFinancialRecordRepository.sumRefunds(),
                "cancellationByBooking", cancellationByBooking);
    }

    // --- OTHER STUBS ---
    public List<Route> getAllRoutes() { return Collections.emptyList(); }
    public Route getRouteById(Long id) { return null; }
    public Route createRoute(RouteRequest request) { return null; }
    public Route updateRoute(Long id, RouteRequest request) { return null; }
    public void deleteRoute(Long id) {}

    public List<Vehicle> getAllVehicles() { return Collections.emptyList(); }
    public Vehicle createVehicle(VehicleRequest request) { return null; }
    public Vehicle updateVehicle(Long id, VehicleRequest request) { return null; }
    public void deleteVehicle(Long id) {}

    public Object ask(ChatbotRequest request) { return null; }
}
