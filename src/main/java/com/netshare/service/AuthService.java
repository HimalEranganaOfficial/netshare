// package com.netshare.service;

// import java.time.LocalDateTime;

// import com.netshare.user.User;

// /**
//  * CLASS 09 - AuthService (service class)
//  *
//  * Login, logout, password security and permission checks.
//  * Hint: the JDK already has a secure hashing method (PBKDF2WithHmacSHA256 in
//  * javax.crypto.SecretKeyFactory), so no extra library is needed.
//  *
//  * Owner: auth-service branch.
//  */
// public class AuthService {

//     /** The actions whose permission can be checked with isAllowed(...). */
//     public enum Action {
//         ENTER_BILL,
//         RECORD_PAYMENT,
//         MANAGE_USERS
//     }

//     private User currentUser;                    // the logged-in user, null if nobody is logged in
//     private int failedAttempts;                  // continuous wrong login attempts
//     private LocalDateTime lockedUntil;           // extra field: when the temporary block ends
//     private DatabaseManager databaseManager;

//     public AuthService(DatabaseManager databaseManager) {
//         this.databaseManager = databaseManager;
//     }

//     // ---- FR1: log in and return the correct User subclass (Admin, Moderator or Member) ----
//     public User login(String username, String plainPassword) {
//         // TODO: if locked out -> error; find the user; compare the hashed password with
//         //       the stored hash; on success reset failedAttempts and set currentUser;
//         //       on failure increase failedAttempts (see FR5)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR2: log out and clear the session ----
//     public void logout() {
//         // TODO: currentUser = null
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR3: hash passwords with a secure algorithm and a salt ----
//     public String hashPassword(String plainPassword) {
//         // TODO: create a random salt, hash the password, and return salt + hash as ONE String
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public boolean verifyPassword(String plainPassword, String storedHash) {
//         // TODO: read the salt from storedHash, hash plainPassword with it, compare
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR4: permission check using the polymorphic methods of User ----
//     public boolean isAllowed(Action action) {
//         // TODO: return false if nobody is logged in; otherwise call the matching method of
//         //       currentUser (canEnterBill / canRecordPayment / canManageUsers)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR5: temporary block after several failed attempts ----
//     public boolean isLockedOut() {
//         // TODO: true while lockedUntil is in the future
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- session helpers ----
//     public User getCurrentUser() { return currentUser; }
//     public boolean isLoggedIn() { return currentUser != null; }
// }

package com.netshare.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.time.LocalDateTime;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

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

    // ---- settings for the password hashing (PBKDF2) ----
    private static final int SALT_LENGTH = 16;        // salt size in bytes
    private static final int ITERATIONS = 65536;      // how many times the hash is repeated
    private static final int KEY_LENGTH = 256;        // hash size in bits

    // ---- settings for the temporary block (FR5) ----
    private static final int MAX_FAILED_ATTEMPTS = 3; // wrong tries allowed
    private static final int LOCK_MINUTES = 5;        // how long the user is blocked

    private User currentUser;                    // the logged-in user, null if nobody is logged in
    private int failedAttempts;                  // continuous wrong login attempts
    private LocalDateTime lockedUntil;           // extra field: when the temporary block ends
    private DatabaseManager databaseManager;

    public AuthService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    // ---- FR1: log in and return the correct User subclass (Admin, Moderator or Member) ----
    public User login(String username, String plainPassword) {
        // 1. if the system is locked, do not even check the password
        if (isLockedOut()) {
            throw new IllegalStateException(
                    "Too many failed attempts. Please try again after " + lockedUntil);
        }

        // 2. check that the user typed something
        if (username == null || username.trim().isEmpty()
                || plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Username and password cannot be empty.");
        }

        // 3. find the user in the database (returns null if there is no such user)
        // NOTE: change this line if your DatabaseManager method has a different name
        User user = databaseManager.findUserByUsername(username.trim());

        // 4. compare the typed password with the stored hash
        // NOTE: change getPasswordHash() if your User class uses a different name
        boolean passwordOk = false;
        if (user != null) {
            passwordOk = verifyPassword(plainPassword, user.getPasswordHash());
        }

        // 5. success: reset the counter and remember the user
        if (passwordOk) {
            failedAttempts = 0;
            lockedUntil = null;
            currentUser = user;
            return user;
        }

        // 6. failure: count it, and block the login if there were too many (FR5)
        failedAttempts++;
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lockedUntil = LocalDateTime.now().plusMinutes(LOCK_MINUTES);
            failedAttempts = 0;
            throw new IllegalStateException(
                    "Too many failed attempts. Login is blocked for " + LOCK_MINUTES + " minutes.");
        }

        // same message for "wrong username" and "wrong password" so nobody can guess usernames
        throw new SecurityException("Invalid username or password.");
    }

    // ---- FR2: log out and clear the session ----
    public void logout() {
        currentUser = null;
    }

    // ---- FR3: hash passwords with a secure algorithm and a salt ----
    public String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }

        // create a random salt
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);

        // hash the password using the salt
        byte[] hash = pbkdf2(plainPassword, salt);

        // save salt and hash as ONE String:  salt:hash  (both in Base64 text)
        String saltText = Base64.getEncoder().encodeToString(salt);
        String hashText = Base64.getEncoder().encodeToString(hash);
        return saltText + ":" + hashText;
    }

    public boolean verifyPassword(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null) {
            return false;
        }

        // split the stored text back into salt and hash
        String[] parts = storedHash.split(":");
        if (parts.length != 2) {
            return false;   // the stored text is not in the right format
        }

        byte[] salt;
        byte[] expectedHash;
        try {
            salt = Base64.getDecoder().decode(parts[0]);
            expectedHash = Base64.getDecoder().decode(parts[1]);
        } catch (IllegalArgumentException e) {
            return false;   // not valid Base64
        }

        // hash the typed password with the SAME salt, then compare
        byte[] newHash = pbkdf2(plainPassword, salt);
        return MessageDigest.isEqual(expectedHash, newHash);
    }

    // helper: does the real PBKDF2 work (used by hashPassword and verifyPassword)
    private byte[] pbkdf2(String plainPassword, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(plainPassword.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Password hashing failed.", e);
        }
    }

    // ---- FR4: permission check using the polymorphic methods of User ----
    public boolean isAllowed(Action action) {
        // nobody is logged in -> nothing is allowed
        if (currentUser == null || action == null) {
            return false;
        }

        // each User subclass (Admin, Moderator, Member) decides its own answer
        switch (action) {
            case ENTER_BILL:
                return currentUser.canEnterBill();
            case RECORD_PAYMENT:
                return currentUser.canRecordPayment();
            case MANAGE_USERS:
                return currentUser.canManageUsers();
            default:
                return false;
        }
    }

    // ---- FR5: temporary block after several failed attempts ----
    public boolean isLockedOut() {
        if (lockedUntil == null) {
            return false;
        }
        if (LocalDateTime.now().isBefore(lockedUntil)) {
            return true;    // the block time is not finished yet
        }
        lockedUntil = null; // the block time is over, so clear it
        return false;
    }

    // ---- session helpers ----
    public User getCurrentUser() { return currentUser; }
    public boolean isLoggedIn() { return currentUser != null; }
}