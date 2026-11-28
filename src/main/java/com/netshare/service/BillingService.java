package com.netshare.service;

import java.math.BigDecimal;
import java.util.List;

import com.netshare.data.MonthlyBill;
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
        // TODO: 1) user.canEnterBill() must be true, otherwise throw SecurityException
        //       2) no bill may exist yet for that month and year
        //       3) count the active members, create the MonthlyBill (it calculates the share)
        //       4) save it with databaseManager.insertBill(...) and return it
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR2: total amount due of a member ----
    public BigDecimal calculateTotalDue(Member member) {
        // TODO: sum of sharePerMember of all bills since the month the member joined
        //       (a new member pays only for the months after joining)
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR3: total paid and balance ----
    public BigDecimal calculateTotalPaid(Member member) {
        // TODO: sum of all payments of the member
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Balance = total due - total paid. A negative balance means an advance payment. */
    public BigDecimal calculateBalance(Member member) {
        // TODO: calculateTotalDue(member) minus calculateTotalPaid(member)
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR4: payment status for one month ----
    public PaymentStatus getPaymentStatus(Member member, int month, int year) {
        // TODO: compare the member's share for that bill with the amount paid in that month
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR5: monthly summary of all members ----
    public List<MemberSummaryRow> generateMonthlySummary(int month, int year) {
        // TODO: one row per member with the share, the paid amount and the balance
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- extra methods needed by the Admin reports ----
    public List<Member> getMembersWithUnpaidBalances() {
        // TODO: members whose balance is greater than zero
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public BigDecimal getTotalCollected() {
        // TODO: sum of all payments of all members
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- extra method needed by Admin FR5: correct a wrong bill amount ----
    public void correctBill(User user, int billId, BigDecimal newTotalAmount) {
        // TODO: only a user with canManageUsers() may do this; load the bill, call
        //       setTotalAmount(...) (it recalculates the share) and save with updateBill(...)
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
