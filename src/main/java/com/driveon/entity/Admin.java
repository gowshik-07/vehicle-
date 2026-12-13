package com.driveon.entity;

import com.driveon.model.UserRole;
import jakarta.persistence.*;

/**
 * Inheritance Pillar: Admin extends User with administrative role privileges.
 */
@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "user_id")
public class Admin extends User {

    @Column(name = "admin_role", nullable = false, length = 50)
    private String adminRole = "SUPER_ADMIN";

    protected Admin() {
        super();
    }

    public Admin(String name, String email, String phone, String passwordHash, String adminRole) {
        super(name, email, phone, passwordHash, UserRole.ADMIN);
        setAdminRole(adminRole);
    }

    @Override
    public String getDisplayRoleLabel() {
        return "Administrator (" + adminRole + ")";
    }

    public String getAdminRole() {
        return adminRole;
    }

    public void setAdminRole(String adminRole) {
        if (adminRole == null || adminRole.isBlank()) {
            throw new IllegalArgumentException("Admin role cannot be blank.");
        }
        this.adminRole = adminRole.trim().toUpperCase();
    }
}
