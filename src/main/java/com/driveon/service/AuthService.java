package com.driveon.service;

import com.driveon.dto.AuthRequest;
import com.driveon.dto.AuthResponse;
import com.driveon.dto.ProfileUpdateRequest;
import com.driveon.dto.RegisterRequest;
import com.driveon.entity.Admin;
import com.driveon.entity.Customer;
import com.driveon.entity.User;
import com.driveon.exception.ConflictException;
import com.driveon.exception.ResourceNotFoundException;
import com.driveon.exception.UnauthorizedAccessException;
import com.driveon.repository.CustomerRepository;
import com.driveon.repository.UserRepository;
import com.driveon.security.JwtTokenProvider;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       CustomerRepository customerRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse registerCustomer(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.getEmail())) {
            throw new ConflictException("An account with email " + req.getEmail() + " already exists.");
        }
        if (customerRepository.existsByDrivingLicenseIgnoreCase(req.getDrivingLicense())) {
            throw new ConflictException("Driving licence number is already registered.");
        }

        String hashed = passwordEncoder.encode(req.getPassword());
        Customer customer = new Customer(
                req.getName(),
                req.getEmail(),
                req.getPhone(),
                hashed,
                req.getDrivingLicense(),
                req.getAddress()
        );
        Customer saved = customerRepository.save(customer);
        String token = jwtTokenProvider.generateToken(saved.getEmail(), saved.getRole().name(), saved.getUserId());
        return buildAuthResponse(saved, token);
    }

    public AuthResponse login(AuthRequest req) {
        User user = userRepository.findByEmailIgnoreCase(req.getEmail().trim())
                .orElseThrow(() -> new UnauthorizedAccessException("Invalid email or password."));

        if (!user.isActive()) {
            throw new UnauthorizedAccessException("Account is deactivated. Please contact administrator.");
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(user.getEmail(), req.getPassword()));

        String token = jwtTokenProvider.generateToken(user.getEmail(), user.getRole().name(), user.getUserId());
        return buildAuthResponse(user, token);
    }

    public AuthResponse getProfile(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return buildAuthResponse(user, null);
    }

    @Transactional
    public AuthResponse updateCustomerProfile(String email, ProfileUpdateRequest req) {
        Customer customer = customerRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found."));

        if (!customer.getDrivingLicense().equalsIgnoreCase(req.getDrivingLicense())
                && customerRepository.existsByDrivingLicenseIgnoreCase(req.getDrivingLicense())) {
            throw new ConflictException("Driving licence number is already registered to another account.");
        }

        customer.setName(req.getName());
        customer.setPhone(req.getPhone());
        customer.setDrivingLicense(req.getDrivingLicense());
        customer.setAddress(req.getAddress());

        Customer saved = customerRepository.save(customer);
        return buildAuthResponse(saved, null);
    }

    private AuthResponse buildAuthResponse(User user, String token) {
        AuthResponse res = new AuthResponse();
        res.setToken(token);
        res.setUserId(user.getUserId());
        res.setName(user.getName());
        res.setEmail(user.getEmail());
        res.setPhone(user.getPhone());
        res.setRole(user.getRole());
        res.setRoleLabel(user.getDisplayRoleLabel()); // Polymorphic call!

        if (user instanceof Customer customer) {
            res.setDrivingLicense(customer.getDrivingLicense());
            res.setAddress(customer.getAddress());
        } else if (user instanceof Admin admin) {
            res.setAdminRole(admin.getAdminRole());
        }
        return res;
    }
}
