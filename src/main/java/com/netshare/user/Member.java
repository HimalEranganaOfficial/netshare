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
                                bill.getBillYear(), bill.getBillMonth()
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