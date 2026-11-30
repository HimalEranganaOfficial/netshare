package com.netshare.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.user.Member;
import com.netshare.user.User;

/**
 * CLASS 08 - BillingService (service class)
 *
 * The business logic: bills, dues, paid amounts and balances.
 * Rules: never print or read from the console here, and money is always BigDecimal.
 *
 * Everyone who lives in the boarding place shares the bill equally: the Admin, the
 * Moderator and the Members. So the methods below work with any User, not only Members.
 *
 * Owner: billing-service branch.
 */
public class BillingService {

    /** Payment status of a person for one month (FR4). */
    public enum PaymentStatus {
        PAID,
        PARTIALLY_PAID,
        UNPAID
    }

    /** One row of the monthly summary report (FR5). */
    public record MemberSummaryRow(String memberName, BigDecimal share,
                                   BigDecimal paid, BigDecimal balance) { }

    private DatabaseManager databaseManager;

    public BillingService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    // ---- FR1: add a monthly bill ----
    public MonthlyBill addMonthlyBill(User user, int month, int year, BigDecimal totalAmount) {
        if (user == null || !user.canEnterBill()) {
            throw new SecurityException("You are not allowed to enter a monthly bill.");
        }
        if (month < 1 || month > 12) {
            throw new IllegalArgumentException("Month must be between 1 and 12.");
        }
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bill amount must be greater than zero.");
        }
        if (databaseManager.billExists(month, year)) {
            throw new IllegalStateException("A bill already exists for " + month + "/" + year + ".");
        }

        // Admin, Moderator and Members all share the bill.
        int activeCount = databaseManager.countActiveBillPayers();
        if (activeCount <= 0) {
            throw new IllegalStateException("There are no active people to share the bill.");
        }

        // MonthlyBill calculates sharePerMember itself (calculateShare()).
        MonthlyBill bill = new MonthlyBill(month, year, totalAmount, activeCount, user.getUserId());
        databaseManager.insertBill(bill);
        return bill;
    }

    /**
     * The first month a person pays for: the month a Member joined, or the month the
     * Admin / Moderator account was created.
     */
    public YearMonth getBillingStart(User user) {
        if (user instanceof Member member) {
            return YearMonth.from(member.getJoinedDate());
        }
        return YearMonth.from(user.getCreatedDate());
    }

    // ---- FR2: total amount due of a person ----
    public BigDecimal calculateTotalDue(User user) {
        YearMonth start = getBillingStart(user);
        BigDecimal total = BigDecimal.ZERO;
        for (MonthlyBill bill : databaseManager.findAllBills()) {
            if (isPayableFor(bill, start)) {
                total = total.add(bill.getSharePerMember());
            }
        }
        return total;
    }

    // ---- FR3: total paid and balance ----
    public BigDecimal calculateTotalPaid(User user) {
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : databaseManager.findPaymentsByMember(user.getUserId())) {
            total = total.add(p.getAmountPaid());
        }
        return total;
    }

    /** Balance = total due - total paid. A negative balance means an advance payment. */
    public BigDecimal calculateBalance(User user) {
        return calculateTotalDue(user).subtract(calculateTotalPaid(user));
    }

    // ---- FR4: payment status for one month ----
    public PaymentStatus getPaymentStatus(User user, int month, int year) {
        MonthlyBill bill = requireBill(month, year);

        // Nothing is owed for months before the person started sharing the bill.
        if (!isPayableFor(bill, getBillingStart(user))) {
            return PaymentStatus.PAID;
        }

        BigDecimal share = bill.getSharePerMember();
        BigDecimal paid = paidInMonth(user, month, year);

        if (paid.compareTo(share) >= 0) {
            return PaymentStatus.PAID;
        }
        if (paid.compareTo(BigDecimal.ZERO) > 0) {
            return PaymentStatus.PARTIALLY_PAID;
        }
        return PaymentStatus.UNPAID;
    }

    // ---- FR5: monthly summary of everyone who shares the bill ----
    public List<MemberSummaryRow> generateMonthlySummary(int month, int year) {
        MonthlyBill bill = requireBill(month, year);

        List<MemberSummaryRow> rows = new ArrayList<>();
        for (User person : databaseManager.findAllBillPayers()) {
            if (!isPayableFor(bill, getBillingStart(person))) {
                continue; // had not started sharing the bill yet
            }
            BigDecimal share = bill.getSharePerMember();
            BigDecimal paid = paidInMonth(person, month, year);
            rows.add(new MemberSummaryRow(person.getFullName(), share, paid, share.subtract(paid)));
        }
        return rows;
    }

    // ---- extra methods needed by the Admin reports ----

    /** Everyone (Admin, Moderator and Members) whose balance is greater than zero. */
    public List<User> getUsersWithUnpaidBalances() {
        List<User> result = new ArrayList<>();
        for (User person : databaseManager.findAllBillPayers()) {
            if (calculateBalance(person).compareTo(BigDecimal.ZERO) > 0) {
                result.add(person);
            }
        }
        return result;
    }

    /** Same report, but only the people with the MEMBER role (kept so existing code still compiles). */
    public List<Member> getMembersWithUnpaidBalances() {
        List<Member> result = new ArrayList<>();
        for (User person : getUsersWithUnpaidBalances()) {
            if (person instanceof Member member) {
                result.add(member);
            }
        }
        return result;
    }

    public BigDecimal getTotalCollected() {
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : databaseManager.findAllPayments()) {
            total = total.add(p.getAmountPaid());
        }
        return total;
    }

    // ---- extra method needed by Admin FR5: correct a wrong bill amount ----
    public void correctBill(User user, int billId, BigDecimal newTotalAmount) {
        if (user == null || !user.canManageUsers()) {
            throw new SecurityException("You are not allowed to correct a bill.");
        }
        if (newTotalAmount == null || newTotalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Bill amount must be greater than zero.");
        }
        MonthlyBill bill = databaseManager.findBillById(billId);
        if (bill == null) {
            throw new IllegalArgumentException("No bill found with id " + billId + ".");
        }
        bill.setTotalAmount(newTotalAmount); // recalculates the share
        databaseManager.updateBill(bill);
    }

    // ---- private helpers ----
    private MonthlyBill requireBill(int month, int year) {
        MonthlyBill bill = databaseManager.findBillByMonth(month, year);
        if (bill == null) {
            throw new IllegalStateException("No bill has been entered for " + month + "/" + year + ".");
        }
        return bill;
    }

    /** A person pays for the month they started sharing the bill and every month after it. */
    private boolean isPayableFor(MonthlyBill bill, YearMonth start) {
        return !YearMonth.of(bill.getBillYear(), bill.getBillMonth()).isBefore(start);
    }

    /** Sum of the person's payments whose payment date falls in the given month. */
    private BigDecimal paidInMonth(User user, int month, int year) {
        YearMonth target = YearMonth.of(year, month);
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : databaseManager.findPaymentsByMember(user.getUserId())) {
            if (YearMonth.from(p.getPaymentDate()).equals(target)) {
                total = total.add(p.getAmountPaid());
            }
        }
        return total;
    }
}
