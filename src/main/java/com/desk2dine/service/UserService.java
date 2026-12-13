package com.desk2dine.service;

import com.desk2dine.dto.RegisterForm;
import com.desk2dine.model.Role;
import com.desk2dine.model.User;
import com.desk2dine.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User u = users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("No such user"));
        return org.springframework.security.core.userdetails.User
                .withUsername(u.getUsername())
                .password(u.getPassword())
                .roles(u.getRole().name())
                .disabled(!u.isEnabled())
                .build();
    }

    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username) {
        return users.findByUsernameIgnoreCase(username);
    }

    @Transactional(readOnly = true)
    public User require(String username) {
        return users.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new IllegalStateException("Signed-in user no longer exists"));
    }

    @Transactional(readOnly = true)
    public boolean usernameTaken(String username) {
        return users.existsByUsernameIgnoreCase(username);
    }

    @Transactional
    public User registerFaculty(RegisterForm f) {
        return createUser(f.getUsername().trim(), f.getFullName().trim(), f.getDepartment().trim(),
                f.getPhone() == null ? null : f.getPhone().trim(), f.getPassword(), Role.FACULTY);
    }

    @Transactional
    public User createUser(String username, String fullName, String department, String phone,
                           String rawPassword, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setFullName(fullName);
        u.setDepartment(department);
        u.setPhone(phone == null || phone.isBlank() ? null : phone);
        u.setPassword(encoder.encode(rawPassword));
        u.setRole(role);
        return users.save(u);
    }
}
