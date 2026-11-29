// package com.netshare.user;

// import java.time.LocalDate;

// /**
//  * CLASS 01 - User (abstract class)
//  *
//  * Base class for every person who uses the system. Holds the common data and
//  * declares the permission methods that each role overrides (polymorphism).
//  *
//  * Owner: user-hierarchy branch.
//  */
// public abstract class User {

//     private int userId;              // generated automatically by the database
//     private String fullName;
//     private String username;         // unique login name
//     private String passwordHash;     // hashed password, the plain password is never stored
//     private String phoneNumber;
//     private Role role;
//     private boolean active;          // true while the person lives in the boarding place
//     private LocalDate createdDate;

//     /** Creates a NEW user that is not saved yet. userId is set after the database insert. */
//     protected User(String fullName, String username, String passwordHash,
//                    String phoneNumber, Role role) {
//         setFullName(fullName);
//         setUsername(username);
//         setPasswordHash(passwordHash);
//         setPhoneNumber(phoneNumber);
//         setRole(role);
//         this.active = true;
//         this.createdDate = LocalDate.now();
//     }

//     /** Re-creates a user that was loaded from the database. */
//     protected User(int userId, String fullName, String username, String passwordHash,
//                    String phoneNumber, Role role, boolean active, LocalDate createdDate) {
//         this.userId = userId;
//         this.fullName = fullName;
//         this.username = username;
//         this.passwordHash = passwordHash;
//         this.phoneNumber = phoneNumber;
//         this.role = role;
//         this.active = active;
//         this.createdDate = createdDate;
//     }

//     // ---- FR1: getters and setters with validation (encapsulation) ----

//     public int getUserId() { return userId; }
//     public void setUserId(int userId) { this.userId = userId; }

//     public String getFullName() { return fullName; }
//     public void setFullName(String fullName) {
//         // TODO: validate (not null, not blank)
//         this.fullName = fullName;
//     }

//     public String getUsername() { return username; }
//     public void setUsername(String username) {
//         // TODO: validate (not null, not blank, no spaces)
//         this.username = username;
//     }

//     public String getPasswordHash() { return passwordHash; }
//     public void setPasswordHash(String passwordHash) {
//         // TODO: validate (not null, not blank)
//         this.passwordHash = passwordHash;
//     }

//     public String getPhoneNumber() { return phoneNumber; }
//     public void setPhoneNumber(String phoneNumber) {
//         // TODO: validate the phone number format
//         this.phoneNumber = phoneNumber;
//     }

//     public Role getRole() { return role; }
//     public void setRole(Role role) {
//         // TODO: validate (not null)
//         this.role = role;
//     }

//     public boolean isActive() { return active; }
//     public void setActive(boolean active) { this.active = active; }

//     public LocalDate getCreatedDate() { return createdDate; }
//     public void setCreatedDate(LocalDate createdDate) { this.createdDate = createdDate; }

//     // ---- FR2: role title shown on the screen ----
//     public abstract String getRoleName();

//     // ---- FR3: permission methods, overridden by every subclass ----
//     public abstract boolean canEnterBill();
//     public abstract boolean canRecordPayment();
//     public abstract boolean canManageUsers();

//     // ---- FR4: basic profile text, subclasses can extend it ----
//     public String displayProfile() {
//         // TODO: return text such as "Name: ..., Username: ..., Role: ..., Phone: ..., Status: Active"
//         throw new UnsupportedOperationException("Not implemented yet");
//     }
// }


package com.netshare.user;

import java.time.LocalDate;

/**
 * CLASS 01 - User (abstract class)
 *
 * Base class for every person who uses the system.
 * Holds common data and declares permission methods
 * that each role overrides (polymorphism).
 */
public abstract class User {

    private int userId;
    private String fullName;
    private String username;
    private String passwordHash;
    private String phoneNumber;
    private Role role;
    private boolean active;
    private LocalDate createdDate;

    // Constructor for a new user
    protected User(String fullName, String username,
                   String passwordHash, String phoneNumber,
                   Role role) {

        setFullName(fullName);
        setUsername(username);
        setPasswordHash(passwordHash);
        setPhoneNumber(phoneNumber);
        setRole(role);

        this.active = true;
        this.createdDate = LocalDate.now();
    }

    // Constructor for a user loaded from database
    protected User(int userId, String fullName, String username,
                   String passwordHash, String phoneNumber,
                   Role role, boolean active, LocalDate createdDate) {

        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.active = active;
        this.createdDate = createdDate;
    }

    // Getters and Setters

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "Full name cannot be null or blank."
            );
        }

        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username cannot be null or blank."
            );
        }

        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Password hash cannot be null or blank."
            );
        }

        this.passwordHash = passwordHash;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {

        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException(
                    "Phone number cannot be null or blank."
            );
        }

        this.phoneNumber = phoneNumber;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {

        if (role == null) {
            throw new IllegalArgumentException(
                    "Role cannot be null."
            );
        }

        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDate getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDate createdDate) {

        if (createdDate == null) {
            throw new IllegalArgumentException(
                    "Created date cannot be null."
            );
        }

        this.createdDate = createdDate;
    }

    // FR2: Role name
    public abstract String getRoleName();

    // FR3: Permission methods
    public abstract boolean canEnterBill();

    public abstract boolean canRecordPayment();

    public abstract boolean canManageUsers();

    // FR4: Display user profile
    public String displayProfile() {

        String statusText = active ? "Active" : "Inactive";

        return String.format(
                "Name: %s,\nUsername: %s,\nRole: %s,\nStatus: %s",
                fullName, username, getRoleName(), statusText
        );
    }
}