// package com.netshare.user;

// import java.math.BigDecimal;
// import java.time.LocalDate;
// import java.util.List;

// import com.netshare.data.Payment;
// import com.netshare.data.VpnSubscription;
// import com.netshare.service.AuthService;
// import com.netshare.service.BillingService;
// import com.netshare.service.DatabaseManager;

// /**
//  * CLASS 02 - Admin (extends User)
//  *
//  * The system administrator (owner of the router). Manages members, payments
//  * and VPN customers. These methods are thin: they check the input and call
//  * the service classes, so the real work stays in the services.
//  *
//  * Owner: user-hierarchy branch.
//  */
// public class Admin extends User {

//     /** Creates a NEW admin (not saved yet). */
//     public Admin(String fullName, String username, String passwordHash, String phoneNumber) {
//         super(fullName, username, passwordHash, phoneNumber, Role.ADMIN);
//     }

//     /** Re-creates an admin loaded from the database. */
//     public Admin(int userId, String fullName, String username, String passwordHash,
//                  String phoneNumber, boolean active, LocalDate createdDate) {
//         super(userId, fullName, username, passwordHash, phoneNumber, Role.ADMIN, active, createdDate);
//     }

//     // ---- FR1: add a new member and create the login details ----
//     public void addMember(Member member, String plainPassword,
//                           AuthService authService, DatabaseManager db) {
//         // TODO: hash the password (authService.hashPassword), set it on the member,
//         //       then save the member with db.insertUser(...)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR2: update a member, or deactivate one who left (history is kept) ----
//     public void updateMember(Member member, DatabaseManager db) {
//         // TODO: validate and call db.updateUser(member)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public void deactivateMember(int memberId, DatabaseManager db) {
//         // TODO: set active = false and save; do NOT delete the payment history
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR3: record a payment received from a member ----
//     public Payment recordPayment(int memberId, BigDecimal amount, LocalDate paymentDate,
//                                  String paymentMethod, String note, DatabaseManager db) {
//         // TODO: create a Payment (recordedBy = this.getUserId()), validate and save it
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR4: add, renew or cancel the VPN subscription of a member ----
//     public VpnSubscription addVpnSubscription(int memberId, String configLabel,
//                                               LocalDate startDate, LocalDate expiryDate,
//                                               DatabaseManager db) {
//         // TODO: create the VpnSubscription and save it
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public void renewVpnSubscription(int memberId, LocalDate newExpiryDate, DatabaseManager db) {
//         // TODO: load the member's subscription, call renew(...), save it
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public void cancelVpnSubscription(int memberId, DatabaseManager db) {
//         // TODO: load the member's subscription, call cancel(), save it
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR5: correct a bill entry when a wrong amount was entered ----
//     public void correctBill(int billId, BigDecimal newTotalAmount, BillingService billingService) {
//         // TODO: call billingService.correctBill(this, billId, newTotalAmount)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR6: reports ----
//     public List<BillingService.MemberSummaryRow> viewMonthlySummary(int month, int year,
//                                                                     BillingService billingService) {
//         // TODO: call billingService.generateMonthlySummary(month, year)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public List<Member> viewMembersWithUnpaidBalances(BillingService billingService) {
//         // TODO: call billingService.getMembersWithUnpaidBalances()
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public BigDecimal viewTotalCollected(BillingService billingService) {
//         // TODO: call billingService.getTotalCollected()
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR7: permission methods (polymorphism) ----
//     @Override
//     public String getRoleName() {
//         // TODO: return "System Admin"
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canEnterBill() {
//         // TODO: return false (entering the monthly bill is the Moderator's job)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canRecordPayment() {
//         // TODO: return true
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canManageUsers() {
//         // TODO: return true
//         throw new UnsupportedOperationException("Not implemented yet");
//     }
// }

package com.netshare.user;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.netshare.data.Payment;
import com.netshare.data.VpnSubscription;
import com.netshare.service.AuthService;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;

public class Admin extends User {

    // Constructor for a new Admin
    public Admin(String fullName, String username, String passwordHash,
                 String phoneNumber) {

        super(fullName, username, passwordHash, phoneNumber, Role.ADMIN);
    }

    // Constructor for an Admin loaded from the database
    public Admin(int userId, String fullName, String username,
                 String passwordHash, String phoneNumber,
                 boolean active, LocalDate createdDate) {

        super(userId, fullName, username, passwordHash,
                phoneNumber, Role.ADMIN, active, createdDate);
    }

    // FR1: Add a new member
    public void addMember(Member member, String plainPassword,
                          AuthService authService, DatabaseManager db) {

        if (member == null || authService == null || db == null) {
            throw new IllegalArgumentException(
                    "Member, AuthService, and DatabaseManager cannot be null."
            );
        }

        if (plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException(
                    "Plain password cannot be null or blank."
            );
        }

        String hashed = authService.hashPassword(plainPassword);

        member.setPasswordHash(hashed);

        db.insertUser(member);
    }

    // FR2: Update a member
    public void updateMember(Member member, DatabaseManager db) {

        if (member == null || db == null) {
            throw new IllegalArgumentException(
                    "Member and DatabaseManager cannot be null."
            );
        }

        db.updateUser(member);
    }

    // Deactivate a member
    public void deactivateMember(int memberId, DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        User user = db.findUserById(memberId);

        if (!(user instanceof Member)) {
            throw new IllegalArgumentException(
                    "Member not found with ID: " + memberId
            );
        }

        user.setActive(false);

        db.updateUser(user);
    }

    // FR3: Record a payment
    public Payment recordPayment(int memberId, BigDecimal amount,
                                 LocalDate paymentDate,
                                 String paymentMethod, String note,
                                 DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        Payment payment = new Payment(
                memberId,
                amount,
                paymentDate,
                paymentMethod,
                this.getUserId(),
                note
        );

        db.insertPayment(payment);

        return payment;
    }

    // FR4: Add a VPN subscription
    public VpnSubscription addVpnSubscription(
            int memberId, String configLabel,
            LocalDate startDate, LocalDate expiryDate,
            DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        VpnSubscription subscription =
                new VpnSubscription(
                        memberId, configLabel, startDate, expiryDate
                );

        db.insertVpnSubscription(subscription);

        return subscription;
    }

    // Renew a VPN subscription
    public void renewVpnSubscription(
            int memberId, LocalDate newExpiryDate,
            DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        VpnSubscription subscription =
                db.findVpnSubscriptionByMember(memberId);

        if (subscription == null) {
            throw new IllegalArgumentException(
                    "No VPN subscription found for member ID: " + memberId
            );
        }

        subscription.renew(newExpiryDate);

        db.updateVpnSubscription(subscription);
    }

    // Cancel a VPN subscription
    public void cancelVpnSubscription(
            int memberId, DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        VpnSubscription subscription =
                db.findVpnSubscriptionByMember(memberId);

        if (subscription == null) {
            throw new IllegalArgumentException(
                    "No VPN subscription found for member ID: " + memberId
            );
        }

        subscription.cancel();

        db.updateVpnSubscription(subscription);
    }

    // FR5: Correct a bill
    public void correctBill(
            int billId, BigDecimal newTotalAmount,
            BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        billingService.correctBill(
                this, billId, newTotalAmount
        );
    }

    // FR6: View monthly summary
    public List<BillingService.MemberSummaryRow> viewMonthlySummary(
            int month, int year, BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        return billingService.generateMonthlySummary(month, year);
    }

    // View members with unpaid balances
    public List<Member> viewMembersWithUnpaidBalances(
            BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        return billingService.getMembersWithUnpaidBalances();
    }

    // View total collected payments
    public BigDecimal viewTotalCollected(
            BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        return billingService.getTotalCollected();
    }

    // FR7: Permission methods

    @Override
    public String getRoleName() {
        return "System Admin";
    }

    @Override
    public boolean canEnterBill() {
        return false;
    }

    @Override
    public boolean canRecordPayment() {
        return true;
    }

    @Override
    public boolean canManageUsers() {
        return true;
    }
}