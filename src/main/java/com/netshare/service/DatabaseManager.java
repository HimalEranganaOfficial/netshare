package com.netshare.service;

import java.sql.Connection;
import java.util.List;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.data.VpnSubscription;
import com.netshare.user.Member;
import com.netshare.user.User;

/**
 * CLASS 10 - DatabaseManager (service class, Singleton)
 *
 * The ONLY class that talks to the SQLite database through JDBC.
 * Rules for this class:
 *   - use PreparedStatement for every query (prevents SQL injection)
 *   - catch SQLException and throw IllegalStateException with a clear message
 *   - "find" methods return null (single object) or an empty list when nothing is found
 *   - tables: users, monthly_bills, payments, vpn_subscriptions
 *     (the users table also needs a joined_date column for members, and
 *      monthly_bills needs a UNIQUE rule on bill_month + bill_year)
 *
 * Owner: database-manager branch.
 */
public class DatabaseManager {

    private static DatabaseManager instance;     // the only object (Singleton)

    private String dbUrl;                        // e.g. "jdbc:sqlite:data/netshare.db"
    private Connection connection;

    /** Private constructor: nobody else can create a DatabaseManager. */
    private DatabaseManager() {
        // TODO: set dbUrl, open the connection and call createTables()
    }

    // ---- FR1: Singleton, open and close the connection ----
    public static synchronized DatabaseManager getInstance() {
        // TODO: create the object the first time, then always return the same one
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void open() {
        // TODO: open the JDBC connection if it is not open already
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void close() {
        // TODO: close the connection
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR2: create the tables on the first run ----
    public void createTables() {
        // TODO: CREATE TABLE IF NOT EXISTS for the four tables
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // ---- FR3: users (Admin, Moderator, Member) ----
    /** Saves a new user and returns the generated userId. */
    public int insertUser(User user) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void updateUser(User user) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void deleteUser(int userId) { throw new UnsupportedOperationException("Not implemented yet"); }

    /** Returns the correct subclass (Admin, Moderator or Member), or null if not found. */
    public User findUserById(int userId) { throw new UnsupportedOperationException("Not implemented yet"); }
    public User findUserByUsername(String username) { throw new UnsupportedOperationException("Not implemented yet"); }

    /** All members, including inactive ones (needed for old bills and history). */
    public List<Member> findAllMembers() { throw new UnsupportedOperationException("Not implemented yet"); }
    public List<Member> findActiveMembers() { throw new UnsupportedOperationException("Not implemented yet"); }
    public int countActiveMembers() { throw new UnsupportedOperationException("Not implemented yet"); }

    // ---- FR3: monthly bills ----
    /** Saves a new bill and returns the generated billId. */
    public int insertBill(MonthlyBill bill) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void updateBill(MonthlyBill bill) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void deleteBill(int billId) { throw new UnsupportedOperationException("Not implemented yet"); }
    public MonthlyBill findBillById(int billId) { throw new UnsupportedOperationException("Not implemented yet"); }
    public MonthlyBill findBillByMonth(int month, int year) { throw new UnsupportedOperationException("Not implemented yet"); }
    public boolean billExists(int month, int year) { throw new UnsupportedOperationException("Not implemented yet"); }

    /** All bills, sorted by year then month. */
    public List<MonthlyBill> findAllBills() { throw new UnsupportedOperationException("Not implemented yet"); }

    // ---- FR3: payments ----
    /** Saves a new payment and returns the generated paymentId. */
    public int insertPayment(Payment payment) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void updatePayment(Payment payment) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void deletePayment(int paymentId) { throw new UnsupportedOperationException("Not implemented yet"); }

    /** All payments of a member, in date order. */
    public List<Payment> findPaymentsByMember(int memberId) { throw new UnsupportedOperationException("Not implemented yet"); }
    public List<Payment> findPaymentsByMemberAndMonth(int memberId, int month, int year) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
    public List<Payment> findAllPayments() { throw new UnsupportedOperationException("Not implemented yet"); }

    // ---- FR3: VPN subscriptions ----
    /** Saves a new subscription and returns the generated subscriptionId. */
    public int insertVpnSubscription(VpnSubscription sub) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void updateVpnSubscription(VpnSubscription sub) { throw new UnsupportedOperationException("Not implemented yet"); }
    public void deleteVpnSubscription(int subscriptionId) { throw new UnsupportedOperationException("Not implemented yet"); }

    /** The subscription of a member, or null if the member is not a VPN customer. */
    public VpnSubscription findVpnSubscriptionByMember(int memberId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
