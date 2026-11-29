// package com.netshare.user;

// import java.math.BigDecimal;
// import java.time.LocalDate;
// import java.util.List;

// import com.netshare.data.MonthlyBill;
// import com.netshare.service.BillingService;
// import com.netshare.service.DatabaseManager;

// /**
//  * CLASS 03 - Moderator (extends User)
//  *
//  * The system moderator (owner of the SIM card). The only thing a moderator can
//  * change is the total amount of the monthly bill.
//  *
//  * Owner: user-hierarchy branch.
//  */
// public class Moderator extends User {

//     /** Creates a NEW moderator (not saved yet). */
//     public Moderator(String fullName, String username, String passwordHash, String phoneNumber) {
//         super(fullName, username, passwordHash, phoneNumber, Role.MODERATOR);
//     }

//     /** Re-creates a moderator loaded from the database. */
//     public Moderator(int userId, String fullName, String username, String passwordHash,
//                      String phoneNumber, boolean active, LocalDate createdDate) {
//         super(userId, fullName, username, passwordHash, phoneNumber, Role.MODERATOR, active, createdDate);
//     }

//     // ---- FR1: enter the total bill amount for a month and year ----
//     public MonthlyBill enterMonthlyBill(int month, int year, BigDecimal totalAmount,
//                                         BillingService billingService) {
//         // TODO: call billingService.addMonthlyBill(this, month, year, totalAmount)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR2: view the history of bills entered earlier (read-only) ----
//     public List<MonthlyBill> viewBillHistory(DatabaseManager db) {
//         // TODO: return db.findAllBills()
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR3: permission methods (polymorphism) ----
//     @Override
//     public String getRoleName() {
//         // TODO: return "System Moderator"
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canEnterBill() {
//         // TODO: return true (the ONLY permission a moderator has)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canRecordPayment() {
//         // TODO: return false
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canManageUsers() {
//         // TODO: return false
//         throw new UnsupportedOperationException("Not implemented yet");
//     }
// }

package com.netshare.user;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.netshare.data.MonthlyBill;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;

/**
 * CLASS 03 - Moderator (extends User)
 *
 * The system moderator (owner of the SIM card).
 * The only thing a moderator can change is
 * the total amount of the monthly bill.
 */
public class Moderator extends User {

    // Constructor for a new Moderator
    public Moderator(String fullName, String username,
                     String passwordHash, String phoneNumber) {

        super(fullName, username, passwordHash,
                phoneNumber, Role.MODERATOR);
    }

    // Constructor for a Moderator loaded from the database
    public Moderator(int userId, String fullName, String username,
                     String passwordHash, String phoneNumber,
                     boolean active, LocalDate createdDate) {

        super(userId, fullName, username, passwordHash,
                phoneNumber, Role.MODERATOR, active, createdDate);
    }

    // FR1: Enter the total bill amount for a month and year
    public MonthlyBill enterMonthlyBill(
            int month, int year, BigDecimal totalAmount,
            BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "Billing Service cannot be null."
            );
        }

        return billingService.addMonthlyBill(
                this, month, year, totalAmount
        );
    }

    // FR2: View the history of previously entered bills
    public List<MonthlyBill> viewBillHistory(DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "Database cannot be null."
            );
        }

        return db.findAllBills();
    }

    // FR3: Permission methods

    @Override
    public String getRoleName() {
        return "System Moderator";
    }

    @Override
    public boolean canEnterBill() {
        return true;
    }

    @Override
    public boolean canRecordPayment() {
        return false;
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }
}