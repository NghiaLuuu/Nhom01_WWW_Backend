package vn.edu.iuh.nhom01_www.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.iuh.nhom01_www.user.model.Customer;
import vn.edu.iuh.nhom01_www.user.model.Staff;
import vn.edu.iuh.nhom01_www.user.repository.CustomerRepository;
import vn.edu.iuh.nhom01_www.user.repository.StaffRepository;

import java.util.*;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final CustomerRepository customerRepository;
    private final StaffRepository staffRepository;

    private static final Map<String, List<String>> LEGACY_EXPANSIONS = Map.ofEntries(
            Map.entry("TRIP_MANAGE", List.of("TRIP_VIEW", "TRIP_CREATE", "TRIP_UPDATE", "TRIP_DELETE")),
            Map.entry("ROUTE_MANAGE", List.of("ROUTE_VIEW", "ROUTE_CREATE", "ROUTE_UPDATE", "ROUTE_DELETE")),
            Map.entry("VEHICLE_MANAGE", List.of("VEHICLE_VIEW", "VEHICLE_CREATE", "VEHICLE_UPDATE", "VEHICLE_DELETE")),
            Map.entry("MANAGE_TICKET", List.of("TICKET_VIEW", "TICKET_CREATE", "TICKET_UPDATE", "TICKET_DELETE")),
            Map.entry("TICKET_MANAGE", List.of("TICKET_VIEW", "TICKET_CREATE", "TICKET_UPDATE", "TICKET_DELETE")),
            Map.entry("STAFF_MANAGE", List.of("STAFF_VIEW", "STAFF_CREATE", "STAFF_UPDATE", "STAFF_DELETE")),
            Map.entry("CUSTOMER_MANAGE", List.of("CUSTOMER_VIEW", "CUSTOMER_UPDATE", "CUSTOMER_DELETE")),
            Map.entry("VIEW_STATISTICS", List.of("REPORT_VIEW", "REPORT_EXPORT"))
    );

    private static final List<String> ALL_ADMIN_PERMISSIONS = List.of(
            "TRIP_MANAGE", "TRIP_VIEW", "TRIP_CREATE", "TRIP_UPDATE", "TRIP_DELETE",
            "ROUTE_MANAGE", "ROUTE_VIEW", "ROUTE_CREATE", "ROUTE_UPDATE", "ROUTE_DELETE",
            "VEHICLE_MANAGE", "VEHICLE_VIEW", "VEHICLE_CREATE", "VEHICLE_UPDATE", "VEHICLE_DELETE",
            "MANAGE_TICKET", "TICKET_MANAGE", "TICKET_VIEW", "TICKET_CREATE", "TICKET_UPDATE", "TICKET_DELETE",
            "STAFF_MANAGE", "STAFF_VIEW", "STAFF_CREATE", "STAFF_UPDATE", "STAFF_DELETE",
            "CUSTOMER_MANAGE", "CUSTOMER_VIEW", "CUSTOMER_UPDATE", "CUSTOMER_DELETE",
            "VIEW_STATISTICS", "REPORT_VIEW", "REPORT_EXPORT",
            "AUDIT_VIEW", "TRACKING_VIEW"
    );

    private void addWithExpansion(Set<String> codes, String rawCode) {
        if (rawCode == null || rawCode.isBlank()) return;
        String code = rawCode.trim();
        codes.add(code);
        List<String> expanded = LEGACY_EXPANSIONS.get(code);
        if (expanded != null) {
            codes.addAll(expanded);
        }
    }

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // Try Customer First
        Customer customer = customerRepository.findByEmail(email);
        if (customer != null) {
            return new CustomUserDetails(customer.getEmail(), customer.getPassword(),
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_CUSTOMER")), customer.getVersion());
        }

        // Try Staff Second
        Staff staff = staffRepository.findByEmail(email);
        if (staff != null) {
            Set<String> authorityCodes = new LinkedHashSet<>();
            if (staff.getRole() != null) {
                String roleName = staff.getRole().getName();
                authorityCodes.add(roleName);

                boolean isAdmin = "ROLE_ADMIN".equalsIgnoreCase(roleName);
                boolean hasCustomPermissions = staff.getPermissions() != null && !staff.getPermissions().isEmpty();

                if (isAdmin) {
                    authorityCodes.addAll(ALL_ADMIN_PERMISSIONS);
                    if (staff.getRole().getPermissions() != null) {
                        staff.getRole().getPermissions().forEach(p -> addWithExpansion(authorityCodes, p.getCode()));
                    }
                    if (hasCustomPermissions) {
                        staff.getPermissions().forEach(p -> addWithExpansion(authorityCodes, p));
                    }
                } else if (hasCustomPermissions) {
                    // Use exact granular permissions assigned to this staff member
                    staff.getPermissions().forEach(p -> addWithExpansion(authorityCodes, p));
                } else if (staff.getRole().getPermissions() != null) {
                    // Fallback to default role permissions if staff has no custom overrides
                    staff.getRole().getPermissions().forEach(p -> addWithExpansion(authorityCodes, p.getCode()));
                }
            }

            List<GrantedAuthority> authorities = authorityCodes.stream()
                    .map(SimpleGrantedAuthority::new)
                    .map(GrantedAuthority.class::cast)
                    .toList();
            return new CustomUserDetails(staff.getEmail(), staff.getPassword(), authorities, staff.getVersion());
        }

        throw new UsernameNotFoundException("User not found with email: " + email);
    }
}
