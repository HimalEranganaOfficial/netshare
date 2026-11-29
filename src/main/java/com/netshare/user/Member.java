// package com.netshare.user;

// import java.math.BigDecimal;
// import java.time.LocalDate;
// import java.util.List;

// import com.netshare.data.MonthlyBill;
// import com.netshare.data.Payment;
// import com.netshare.data.VpnSubscription;
// import com.netshare.service.BillingService;
// import com.netshare.service.DatabaseManager;

// /**
//  * CLASS 04 - Member (extends User)
//  *
//  * A boarder who shares the internet bill. Members have view-only access to
//  * their own details.
//  *
//  * Owner: user-hierarchy branch.
//  */
// public class Member extends User {

//     private LocalDate joinedDate;               // a new member pays only for the months after joining
//     private VpnSubscription vpnSubscription;    // null if the member is not a VPN customer

//     /** Creates a NEW member (not saved yet). */
//     public Member(String fullName, String username, String passwordHash,
//                   String phoneNumber, LocalDate joinedDate) {
//         super(fullName, username, passwordHash, phoneNumber, Role.MEMBER);
//         this.joinedDate = joinedDate;
//     }

//     /** Re-creates a member loaded from the database. */
//     public Member(int userId, String fullName, String username, String passwordHash,
//                   String phoneNumber, boolean active, LocalDate createdDate,
//                   LocalDate joinedDate) {
//         super(userId, fullName, username, passwordHash, phoneNumber, Role.MEMBER, active, createdDate);
//         this.joinedDate = joinedDate;
//     }

//     public LocalDate getJoinedDate() { return joinedDate; }
//     public void setJoinedDate(LocalDate joinedDate) {
//         // TODO: validate (not null, not in the future)
//         this.joinedDate = joinedDate;
//     }

//     public VpnSubscription getVpnSubscription() { return vpnSubscription; }
//     public void setVpnSubscription(VpnSubscription vpnSubscription) {
//         this.vpnSubscription = vpnSubscription;
//     }

//     // ---- FR1: member profile, with a "VPN User" label for VPN customers ----
//     @Override
//     public String displayProfile() {
//         // TODO: start from super.displayProfile() and add the joined date and "VPN User" label
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR2: monthly bill values and the member's share for each month ----
//     public List<MonthlyBill> viewMonthlyBills(DatabaseManager db) {
//         // TODO: return the bills since the member joined (db.findAllBills() filtered by joinedDate)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR3: payment history (dates and amounts) ----
//     public List<Payment> viewPaymentHistory(DatabaseManager db) {
//         // TODO: return db.findPaymentsByMember(getUserId())
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR4: total paid, and the amount that still has to be paid ----
//     public BigDecimal viewTotalPaid(BillingService billingService) {
//         // TODO: call billingService.calculateTotalPaid(this)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     public BigDecimal viewBalance(BillingService billingService) {
//         // TODO: call billingService.calculateBalance(this)
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR5: is this member a VPN customer? ----
//     public boolean isVpnCustomer() {
//         // TODO: true if vpnSubscription is not null AND vpnSubscription.isActive()
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     // ---- FR6: permission methods, all false (view-only) ----
//     @Override
//     public String getRoleName() {
//         // TODO: return "Member"
//         throw new UnsupportedOperationException("Not implemented yet");
//     }

//     @Override
//     public boolean canEnterBill() {
//         // TODO: return false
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
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.data.VpnSubscription;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;

/**
 * CLASS 04 - Member (extends User)
 *
 * A boarder who shares the internet bill.
 * Members have view-only access to their own details.
 */
public class Member extends User {

    private LocalDate joinedDate;
    private VpnSubscription vpnSubscription;

    // Constructor for a new Member
    public Member(String fullName, String username, String passwordHash,
                  String phoneNumber, LocalDate joinedDate) {

        super(fullName, username, passwordHash,
                phoneNumber, Role.MEMBER);

        setJoinedDate(joinedDate);
    }

    // Constructor for a Member loaded from the database
    public Member(int userId, String fullName, String username,
                  String passwordHash, String phoneNumber,
                  boolean active, LocalDate createdDate,
                  LocalDate joinedDate) {

        super(userId, fullName, username, passwordHash,
                phoneNumber, Role.MEMBER, active, createdDate);

        setJoinedDate(joinedDate);
    }

    // Getters and setters
    public LocalDate getJoinedDate() {
        return joinedDate;
    }

    public void setJoinedDate(LocalDate joinedDate) {

        if (joinedDate == null) {
            throw new IllegalArgumentException(
                    "Joined date cannot be null."
            );
        }

        if (joinedDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Joined date cannot be in the future."
            );
        }

        this.joinedDate = joinedDate;
    }

    public VpnSubscription getVpnSubscription() {
        return vpnSubscription;
    }

    public void setVpnSubscription(VpnSubscription vpnSubscription) {
        this.vpnSubscription = vpnSubscription;
    }

    // FR1: Display member profile
    @Override
    public String displayProfile() {

        String baseProfile =
                super.displayProfile() + ", Joined: " + joinedDate;

        if (isVpnCustomer()) {
            return baseProfile + " [VPN User]";
        }

        return baseProfile;
    }

    // FR2: View monthly bills
    public List<MonthlyBill> viewMonthlyBills(DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        YearMonth joinedMonth = YearMonth.from(joinedDate);

        return db.findAllBills().stream()
                .filter(bill ->
                        !YearMonth.of(
                                bill.getYear(), bill.getMonth()
                        ).isBefore(joinedMonth)
                )
                .collect(Collectors.toList());
    }

    // FR3: View payment history
    public List<Payment> viewPaymentHistory(DatabaseManager db) {

        if (db == null) {
            throw new IllegalArgumentException(
                    "DatabaseManager cannot be null."
            );
        }

        return db.findPaymentsByMember(getUserId());
    }

    // FR4: View total paid amount
    public BigDecimal viewTotalPaid(BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        return billingService.calculateTotalPaid(this);
    }

    // View remaining balance
    public BigDecimal viewBalance(BillingService billingService) {

        if (billingService == null) {
            throw new IllegalArgumentException(
                    "BillingService cannot be null."
            );
        }

        return billingService.calculateBalance(this);
    }

    // FR5: Check whether this member is a VPN customer
    public boolean isVpnCustomer() {

        return vpnSubscription != null
                && vpnSubscription.isActive();
    }

    // FR6: Permission methods

    @Override
    public String getRoleName() {
        return "Member";
    }

    @Override
    public boolean canEnterBill() {
        return false;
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