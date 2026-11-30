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
 * Owner: billing-service branch.
 */
public class BillingService {

    /** Payment status of a member for one month (FR4). */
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

        int activeCount = databaseManager.countActiveMembers();
        if (activeCount <= 0) {
            throw new IllegalStateException("There are no active members to share the bill.");
        }

        // MonthlyBill calculates sharePerMember itself (calculateShare()).
        MonthlyBill bill = new MonthlyBill(month, year, totalAmount, activeCount, user.getUserId());
        databaseManager.insertBill(bill);
        return bill;
    }

    // ---- FR2: total amount due of a member ----
    public BigDecimal calculateTotalDue(Member member) {
        YearMonth joined = YearMonth.from(member.getJoinedDate());
        BigDecimal total = BigDecimal.ZERO;
        for (MonthlyBill bill : databaseManager.findAllBills()) {
            if (isPayableFor(bill, joined)) {
                total = total.add(bill.getSharePerMember());
            }
        }
        return total;
    }

    // ---- FR3: total paid and balance ----
    public BigDecimal calculateTotalPaid(Member member) {
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : databaseManager.findPaymentsByMember(member.getUserId())) {
            total = total.add(p.getAmountPaid());
        }
        return total;
    }

    /** Balance = total due - total paid. A negative balance means an advance payment. */
    public BigDecimal calculateBalance(Member member) {
        return calculateTotalDue(member).subtract(calculateTotalPaid(member));
    }

    // ---- FR4: payment status for one month ----
    public PaymentStatus getPaymentStatus(Member member, int month, int year) {
        MonthlyBill bill = requireBill(month, year);

        // Nothing is owed for months before the joining month.
        if (!isPayableFor(bill, YearMonth.from(member.getJoinedDate()))) {
            return PaymentStatus.PAID;
        }

        BigDecimal share = bill.getSharePerMember();
        BigDecimal paid = paidInMonth(member, month, year);

        if (paid.compareTo(share) >= 0) {
            return PaymentStatus.PAID;
        }
        if (paid.compareTo(BigDecimal.ZERO) > 0) {
            return PaymentStatus.PARTIALLY_PAID;
        }
        return PaymentStatus.UNPAID;
    }

    // ---- FR5: monthly summary of all members ----
    public List<MemberSummaryRow> generateMonthlySummary(int month, int year) {
        MonthlyBill bill = requireBill(month, year);

        List<MemberSummaryRow> rows = new ArrayList<>();
        for (Member m : databaseManager.findAllMembers()) {
            if (!isPayableFor(bill, YearMonth.from(m.getJoinedDate()))) {
                continue; // had not joined yet
            }
            BigDecimal share = bill.getSharePerMember();
            BigDecimal paid = paidInMonth(m, month, year);
            rows.add(new MemberSummaryRow(m.getFullName(), share, paid, share.subtract(paid)));
        }
        return rows;
    }

    // ---- extra methods needed by the Admin reports ----
    public List<Member> getMembersWithUnpaidBalances() {
        List<Member> result = new ArrayList<>();
        for (Member m : databaseManager.findAllMembers()) {
            if (calculateBalance(m).compareTo(BigDecimal.ZERO) > 0) {
                result.add(m);
            }
        }
        return result;
    }

    public BigDecimal getTotalCollected() {
        BigDecimal total = BigDecimal.ZERO;
        for (Member m : databaseManager.findAllMembers()) {
            total = total.add(calculateTotalPaid(m));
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

    /** A member pays for the month of joining and every month after it (same rule as Member.viewMonthlyBills). */
    private boolean isPayableFor(MonthlyBill bill, YearMonth joined) {
        return !YearMonth.of(bill.getBillYear(), bill.getBillMonth()).isBefore(joined);
    }

    /** Sum of the member's payments whose payment date falls in the given month. */
    private BigDecimal paidInMonth(Member member, int month, int year) {
        YearMonth target = YearMonth.of(year, month);
        BigDecimal total = BigDecimal.ZERO;
        for (Payment p : databaseManager.findPaymentsByMember(member.getUserId())) {
            if (YearMonth.from(p.getPaymentDate()).equals(target)) {
                total = total.add(p.getAmountPaid());
            }
        }
        return total;
    }
}