package com.netshare.service;

import java.time.LocalDateTime;

import com.netshare.user.User;

/**
 * CLASS 09 - AuthService (service class)
 *
 * Login, logout, password security and permission checks.
 * Hint: the JDK already has a secure hashing method (PBKDF2WithHmacSHA256 in
 * javax.crypto.SecretKeyFactory), so no extra library is needed.
 *
 * Owner: auth-service branch.
 */
public class AuthService {

    /** The actions whose permission can be checked with isAllowed(...). */
    public enum Action {
        ENTER_BILL,
        RECORD_PAYMENT,
        MANAGE_USERS
    }

    private User currentUser;                    // the logged-in user, null if nobody is logged in
    private int failedAttempts;                  // continuous wrong login attempts
    private LocalDateTime lockedUntil;           // extra field: when the temporary block ends
    private DatabaseManager databaseManager;

    public AuthService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    // ---- FR1: log in and return the correct User subclass (Admin, Moderator or Member) ----
    public User login(String username, String plainPassword) {
        // TODO: if locked out -> error; find the user; compare the hashed password with
        //       the stored hash; on success reset failedAttempts and set currentUser;
        //       on failure increase failedAttempts (see FR5)
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR2: log out and clear the session ----
    public void logout() {
        // TODO: currentUser = null
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR3: hash passwords with a secure algorithm and a salt ----
    public String hashPassword(String plainPassword) {
        // TODO: create a random salt, hash the password, and return salt + hash as ONE String
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean verifyPassword(String plainPassword, String storedHash) {
        // TODO: read the salt from storedHash, hash plainPassword with it, compare
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR4: permission check using the polymorphic methods of User ----
    public boolean isAllowed(Action action) {
        // TODO: return false if nobody is logged in; otherwise call the matching method of
        //       currentUser (canEnterBill / canRecordPayment / canManageUsers)
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR5: temporary block after several failed attempts ----
    public boolean isLockedOut() {
        // TODO: true while lockedUntil is in the future
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- session helpers ----
    public User getCurrentUser() { return currentUser; }
    public boolean isLoggedIn() { return currentUser != null; }
}
