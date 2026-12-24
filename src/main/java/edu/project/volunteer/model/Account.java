package edu.project.volunteer.model;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public enum Role { ORGANIZER, VOLUNTEER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private
    Long id;

    @Column(nullable = false, unique = true, length = 60)
    private
    String username;

    @Column(nullable = false)
    private
    String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private
    Role role;

    protected Account() {}

    public Account(String username, String passwordHash, Role role) {
        this.setUsername(username);
        this.setPasswordHash(passwordHash);
        this.setRole(role);
    }
}
