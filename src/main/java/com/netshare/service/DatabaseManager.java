package com.netshare.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.data.VpnStatus;
import com.netshare.data.VpnSubscription;
import com.netshare.user.Admin;
import com.netshare.user.Member;
import com.netshare.user.Moderator;
import com.netshare.user.Role;
import com.netshare.user.User;

/**
 * CLASS 10 - DatabaseManager (service class, Singleton)
 *
 * The ONLY class that talks to the SQLite database through JDBC.
 *
 * Rules used in this class:
 *   - every query is a PreparedStatement (prevents SQL injection)
 *   - SQLException is caught and rethrown as IllegalStateException with a clear message
 *   - "find" methods return null (one object) or an empty list when nothing is found
 *   - "insert" methods return the generated id AND set it on the object that was saved
 *   - dates are stored as text (yyyy-mm-dd); money is stored as text (BigDecimal.toPlainString)
 *     so that no rounding error can creep in; sums are calculated in Java, not in SQL
 *   - the public methods are synchronized because the web server will use several threads
 *
 * The database file is "data/netshare.db" (created automatically). To use another file,
 * start Java with  -Dnetshare.db=path/to/file.db
 */
public class DatabaseManager {

    private static final String DEFAULT_DB_FILE = "data/netshare.db";

    private static DatabaseManager instance;     // the only object (Singleton)

    private String dbUrl;                        // e.g. "jdbc:sqlite:data/netshare.db"
    private Connection connection;

    /** Little helper so that the query methods can share one piece of code. */
    @FunctionalInterface
    private interface SqlBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private static final SqlBinder NO_PARAMS = ps -> { };

    /** Private constructor: nobody else can create a DatabaseManager. */
    private DatabaseManager() {
        String file = System.getProperty("netshare.db", DEFAULT_DB_FILE);
        createParentFolder(file);
        this.dbUrl = "jdbc:sqlite:" + file;
        open();
        createTables();
    }

    // ---- FR1: Singleton, open and close the connection ----

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public synchronized void open() {
        try {
            if (connection != null && !connection.isClosed()) {
                return;
            }
            connection = DriverManager.getConnection(dbUrl);
            try (Statement st = connection.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");   // SQLite has this switched off by default
            }
        } catch (SQLException e) {
            throw fail("opening the database", e);
        }
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            throw fail("closing the database", e);
        }
    }

    /** Returns the open connection (opens it again if it was closed). */
    private Connection conn() {
        open();
        return connection;
    }

    // ---- FR2: create the tables on the first run ----

    public synchronized void createTables() {
        String[] statements = {
            "CREATE TABLE IF NOT EXISTS users ("
                + " user_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " full_name TEXT NOT NULL,"
                + " username TEXT NOT NULL UNIQUE,"
                + " password_hash TEXT NOT NULL,"
                + " phone_number TEXT,"
                + " role TEXT NOT NULL CHECK (role IN ('ADMIN','MODERATOR','MEMBER')),"
                + " active INTEGER NOT NULL DEFAULT 1,"
                + " created_date TEXT NOT NULL,"
                + " joined_date TEXT)",

            "CREATE TABLE IF NOT EXISTS monthly_bills ("
                + " bill_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " bill_month INTEGER NOT NULL CHECK (bill_month BETWEEN 1 AND 12),"
                + " bill_year INTEGER NOT NULL,"
                + " total_amount TEXT NOT NULL,"
                + " active_member_count INTEGER NOT NULL,"
                + " share_per_member TEXT NOT NULL,"
                + " entered_by INTEGER NOT NULL REFERENCES users(user_id),"
                + " entered_date TEXT NOT NULL,"
                + " UNIQUE (bill_month, bill_year))",

            "CREATE TABLE IF NOT EXISTS payments ("
                + " payment_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " member_id INTEGER NOT NULL REFERENCES users(user_id),"
                + " amount_paid TEXT NOT NULL,"
                + " payment_date TEXT NOT NULL,"
                + " payment_method TEXT,"
                + " recorded_by INTEGER NOT NULL REFERENCES users(user_id),"
                + " note TEXT)",

            "CREATE TABLE IF NOT EXISTS vpn_subscriptions ("
                + " subscription_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " member_id INTEGER NOT NULL UNIQUE REFERENCES users(user_id),"
                + " config_label TEXT NOT NULL,"
                + " start_date TEXT NOT NULL,"
                + " expiry_date TEXT NOT NULL,"
                + " status TEXT NOT NULL CHECK (status IN ('ACTIVE','EXPIRED','CANCELLED')))"
        };
        try (Statement st = conn().createStatement()) {
            for (String sql : statements) {
                st.execute(sql);
            }
        } catch (SQLException e) {
            throw fail("creating the tables", e);
        }
    }

    // =====================================================================
    //  FR3: users (Admin, Moderator, Member)
    // =====================================================================

    /** Saves a new user and returns the generated userId (also set on the object). */
    public synchronized int insertUser(User user) {
        String sql = "INSERT INTO users (full_name, username, password_hash, phone_number, role,"
                + " active, created_date, joined_date) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getPhoneNumber());
            ps.setString(5, user.getRole().name());
            ps.setInt(6, user.isActive() ? 1 : 0);
            ps.setString(7, dateText(user.getCreatedDate()));
            setNullableText(ps, 8, joinedDateOf(user));
            ps.executeUpdate();
            int id = readGeneratedId();
            user.setUserId(id);
            return id;
        } catch (SQLException e) {
            throw fail("saving the user", e);
        }
    }

    public synchronized void updateUser(User user) {
        String sql = "UPDATE users SET full_name=?, username=?, password_hash=?, phone_number=?,"
                + " role=?, active=?, joined_date=? WHERE user_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, user.getFullName());
            ps.setString(2, user.getUsername());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getPhoneNumber());
            ps.setString(5, user.getRole().name());
            ps.setInt(6, user.isActive() ? 1 : 0);
            setNullableText(ps, 7, joinedDateOf(user));
            ps.setInt(8, user.getUserId());
            requireRow(ps.executeUpdate(), "user");
        } catch (SQLException e) {
            throw fail("updating the user", e);
        }
    }

    public synchronized void deleteUser(int userId) {
        deleteById("DELETE FROM users WHERE user_id=?", userId, "user");
    }

    /** Returns the correct subclass (Admin, Moderator or Member), or null if not found. */
    public synchronized User findUserById(int userId) {
        return firstOrNull(queryUsers("SELECT * FROM users WHERE user_id=?", ps -> ps.setInt(1, userId)));
    }

    public synchronized User findUserByUsername(String username) {
        return firstOrNull(queryUsers("SELECT * FROM users WHERE username=?", ps -> ps.setString(1, username)));
    }

    /** All members, including inactive ones (needed for old bills and history). */
    public synchronized List<Member> findAllMembers() {
        return toMembers(queryUsers("SELECT * FROM users WHERE role='MEMBER' ORDER BY user_id", NO_PARAMS));
    }

    public synchronized List<Member> findActiveMembers() {
        return toMembers(queryUsers("SELECT * FROM users WHERE role='MEMBER' AND active=1 ORDER BY user_id", NO_PARAMS));
    }

    /** Number of active users with the MEMBER role only (the Admin and Moderator are not counted). */
    public synchronized int countActiveMembers() {
        return queryInt("SELECT COUNT(*) FROM users WHERE role='MEMBER' AND active=1");
    }

    /**
     * Everyone who shares the internet bill: the Admin, the Moderator and all Members
     * (active or not, because old bills and payment history still belong to them).
     */
    public synchronized List<User> findAllBillPayers() {
        return queryUsers("SELECT * FROM users ORDER BY user_id", NO_PARAMS);
    }

    /** Number of active people who share the bill (all roles). Used when a bill is entered. */
    public synchronized int countActiveBillPayers() {
        return queryInt("SELECT COUNT(*) FROM users WHERE active=1");
    }

    /** Number of users of every role. Zero means this is the first run. */
    public synchronized int countUsers() {
        return queryInt("SELECT COUNT(*) FROM users");
    }

    // =====================================================================
    //  FR3: monthly bills
    // =====================================================================

    /** Saves a new bill and returns the generated billId (also set on the object). */
    public synchronized int insertBill(MonthlyBill bill) {
        String sql = "INSERT INTO monthly_bills (bill_month, bill_year, total_amount,"
                + " active_member_count, share_per_member, entered_by, entered_date)"
                + " VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, bill.getBillMonth());
            ps.setInt(2, bill.getBillYear());
            ps.setString(3, moneyText(bill.getTotalAmount()));
            ps.setInt(4, bill.getActiveMemberCount());
            ps.setString(5, moneyText(bill.getSharePerMember()));
            ps.setInt(6, bill.getEnteredBy());
            ps.setString(7, dateText(bill.getEnteredDate()));
            ps.executeUpdate();
            int id = readGeneratedId();
            bill.setBillId(id);
            return id;
        } catch (SQLException e) {
            throw fail("saving the bill", e);
        }
    }

    public synchronized void updateBill(MonthlyBill bill) {
        String sql = "UPDATE monthly_bills SET bill_month=?, bill_year=?, total_amount=?,"
                + " active_member_count=?, share_per_member=? WHERE bill_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, bill.getBillMonth());
            ps.setInt(2, bill.getBillYear());
            ps.setString(3, moneyText(bill.getTotalAmount()));
            ps.setInt(4, bill.getActiveMemberCount());
            ps.setString(5, moneyText(bill.getSharePerMember()));
            ps.setInt(6, bill.getBillId());
            requireRow(ps.executeUpdate(), "bill");
        } catch (SQLException e) {
            throw fail("updating the bill", e);
        }
    }

    public synchronized void deleteBill(int billId) {
        deleteById("DELETE FROM monthly_bills WHERE bill_id=?", billId, "bill");
    }

    public synchronized MonthlyBill findBillById(int billId) {
        return firstOrNull(queryBills("SELECT * FROM monthly_bills WHERE bill_id=?", ps -> ps.setInt(1, billId)));
    }

    public synchronized MonthlyBill findBillByMonth(int month, int year) {
        return firstOrNull(queryBills("SELECT * FROM monthly_bills WHERE bill_month=? AND bill_year=?", ps -> {
            ps.setInt(1, month);
            ps.setInt(2, year);
        }));
    }

    public synchronized boolean billExists(int month, int year) {
        return findBillByMonth(month, year) != null;
    }

    /** All bills, sorted by year then month. */
    public synchronized List<MonthlyBill> findAllBills() {
        return queryBills("SELECT * FROM monthly_bills ORDER BY bill_year, bill_month", NO_PARAMS);
    }

    // =====================================================================
    //  FR3: payments
    // =====================================================================

    /** Saves a new payment and returns the generated paymentId (also set on the object). */
    public synchronized int insertPayment(Payment payment) {
        String sql = "INSERT INTO payments (member_id, amount_paid, payment_date, payment_method,"
                + " recorded_by, note) VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, payment.getMemberId());
            ps.setString(2, moneyText(payment.getAmountPaid()));
            ps.setString(3, dateText(payment.getPaymentDate()));
            setNullableText(ps, 4, payment.getPaymentMethod());
            ps.setInt(5, payment.getRecordedBy());
            setNullableText(ps, 6, payment.getNote());
            ps.executeUpdate();
            int id = readGeneratedId();
            payment.setPaymentId(id);
            return id;
        } catch (SQLException e) {
            throw fail("saving the payment", e);
        }
    }

    public synchronized void updatePayment(Payment payment) {
        String sql = "UPDATE payments SET member_id=?, amount_paid=?, payment_date=?,"
                + " payment_method=?, recorded_by=?, note=? WHERE payment_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, payment.getMemberId());
            ps.setString(2, moneyText(payment.getAmountPaid()));
            ps.setString(3, dateText(payment.getPaymentDate()));
            setNullableText(ps, 4, payment.getPaymentMethod());
            ps.setInt(5, payment.getRecordedBy());
            setNullableText(ps, 6, payment.getNote());
            ps.setInt(7, payment.getPaymentId());
            requireRow(ps.executeUpdate(), "payment");
        } catch (SQLException e) {
            throw fail("updating the payment", e);
        }
    }

    public synchronized void deletePayment(int paymentId) {
        deleteById("DELETE FROM payments WHERE payment_id=?", paymentId, "payment");
    }

    /** All payments of a member, in date order. */
    public synchronized List<Payment> findPaymentsByMember(int memberId) {
        return queryPayments("SELECT * FROM payments WHERE member_id=? ORDER BY payment_date, payment_id",
                ps -> ps.setInt(1, memberId));
    }

    /** Payments of a member whose payment date falls in the given month and year. */
    public synchronized List<Payment> findPaymentsByMemberAndMonth(int memberId, int month, int year) {
        LocalDate first = YearMonth.of(year, month).atDay(1);
        LocalDate nextMonth = first.plusMonths(1);
        return queryPayments("SELECT * FROM payments WHERE member_id=? AND payment_date>=? AND payment_date<?"
                + " ORDER BY payment_date, payment_id", ps -> {
            ps.setInt(1, memberId);
            ps.setString(2, first.toString());
            ps.setString(3, nextMonth.toString());
        });
    }

    public synchronized List<Payment> findAllPayments() {
        return queryPayments("SELECT * FROM payments ORDER BY payment_date, payment_id", NO_PARAMS);
    }

    // =====================================================================
    //  FR3: VPN subscriptions
    // =====================================================================

    /** Saves a new subscription and returns the generated subscriptionId (also set on the object). */
    public synchronized int insertVpnSubscription(VpnSubscription sub) {
        String sql = "INSERT INTO vpn_subscriptions (member_id, config_label, start_date, expiry_date,"
                + " status) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, sub.getMemberId());
            ps.setString(2, sub.getConfigLabel());
            ps.setString(3, dateText(sub.getStartDate()));
            ps.setString(4, dateText(sub.getExpiryDate()));
            ps.setString(5, sub.getStatus().name());
            ps.executeUpdate();
            int id = readGeneratedId();
            sub.setSubscriptionId(id);
            return id;
        } catch (SQLException e) {
            throw fail("saving the VPN subscription", e);
        }
    }

    public synchronized void updateVpnSubscription(VpnSubscription sub) {
        String sql = "UPDATE vpn_subscriptions SET config_label=?, start_date=?, expiry_date=?,"
                + " status=? WHERE subscription_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, sub.getConfigLabel());
            ps.setString(2, dateText(sub.getStartDate()));
            ps.setString(3, dateText(sub.getExpiryDate()));
            ps.setString(4, sub.getStatus().name());
            ps.setInt(5, sub.getSubscriptionId());
            requireRow(ps.executeUpdate(), "VPN subscription");
        } catch (SQLException e) {
            throw fail("updating the VPN subscription", e);
        }
    }

    public synchronized void deleteVpnSubscription(int subscriptionId) {
        deleteById("DELETE FROM vpn_subscriptions WHERE subscription_id=?", subscriptionId, "VPN subscription");
    }

    /** The subscription of a member, or null if the member is not a VPN customer. */
    public synchronized VpnSubscription findVpnSubscriptionByMember(int memberId) {
        String sql = "SELECT * FROM vpn_subscriptions WHERE member_id=?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new VpnSubscription(
                            rs.getInt("subscription_id"),
                            rs.getInt("member_id"),
                            rs.getString("config_label"),
                            LocalDate.parse(rs.getString("start_date")),
                            LocalDate.parse(rs.getString("expiry_date")),
                            VpnStatus.valueOf(rs.getString("status")));
                }
                return null;
            }
        } catch (SQLException e) {
            throw fail("reading the VPN subscription", e);
        }
    }

    // =====================================================================
    //  Private helpers
    // =====================================================================

    private List<User> queryUsers(String sql, SqlBinder binder) {
        List<User> users = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            throw fail("reading users", e);
        }
        // attach the VPN subscription to every member (after the ResultSet above is closed)
        for (User user : users) {
            if (user instanceof Member member) {
                member.setVpnSubscription(findVpnSubscriptionByMember(member.getUserId()));
            }
        }
        return users;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String fullName = rs.getString("full_name");
        String username = rs.getString("username");
        String hash = rs.getString("password_hash");
        String phone = rs.getString("phone_number");
        Role role = Role.valueOf(rs.getString("role"));
        boolean active = rs.getInt("active") == 1;
        LocalDate created = LocalDate.parse(rs.getString("created_date"));

        return switch (role) {
            case ADMIN -> new Admin(id, fullName, username, hash, phone, active, created);
            case MODERATOR -> new Moderator(id, fullName, username, hash, phone, active, created);
            case MEMBER -> {
                String joinedText = rs.getString("joined_date");
                LocalDate joined = joinedText == null ? created : LocalDate.parse(joinedText);
                yield new Member(id, fullName, username, hash, phone, active, created, joined);
            }
        };
    }

    private List<MonthlyBill> queryBills(String sql, SqlBinder binder) {
        List<MonthlyBill> bills = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bills.add(new MonthlyBill(
                            rs.getInt("bill_id"),
                            rs.getInt("bill_month"),
                            rs.getInt("bill_year"),
                            new BigDecimal(rs.getString("total_amount")),
                            rs.getInt("active_member_count"),
                            new BigDecimal(rs.getString("share_per_member")),
                            rs.getInt("entered_by"),
                            LocalDate.parse(rs.getString("entered_date"))));
                }
            }
        } catch (SQLException e) {
            throw fail("reading bills", e);
        }
        return bills;
    }

    private List<Payment> queryPayments(String sql, SqlBinder binder) {
        List<Payment> payments = new ArrayList<>();
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    payments.add(new Payment(
                            rs.getInt("payment_id"),
                            rs.getInt("member_id"),
                            new BigDecimal(rs.getString("amount_paid")),
                            LocalDate.parse(rs.getString("payment_date")),
                            rs.getString("payment_method"),
                            rs.getInt("recorded_by"),
                            rs.getString("note")));
                }
            }
        } catch (SQLException e) {
            throw fail("reading payments", e);
        }
        return payments;
    }

    private int queryInt(String sql) {
        try (PreparedStatement ps = conn().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw fail("counting records", e);
        }
    }

    private void deleteById(String sql, int id, String what) {
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setInt(1, id);
            requireRow(ps.executeUpdate(), what);
        } catch (SQLException e) {
            throw fail("deleting the " + what, e);
        }
    }

    /** Id of the row that was just inserted on this connection (works with every SQLite driver version). */
    private int readGeneratedId() throws SQLException {
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new IllegalStateException("The database did not return an id for the new record.");
    }

    private void requireRow(int rowsChanged, String what) {
        if (rowsChanged == 0) {
            throw new IllegalStateException("No " + what + " was found with that id.");
        }
    }

    private List<Member> toMembers(List<User> users) {
        List<Member> members = new ArrayList<>();
        for (User user : users) {
            if (user instanceof Member member) {
                members.add(member);
            }
        }
        return members;
    }

    private static <T> T firstOrNull(List<T> list) {
        return list.isEmpty() ? null : list.get(0);
    }

    private static String joinedDateOf(User user) {
        return user instanceof Member member ? dateText(member.getJoinedDate()) : null;
    }

    private static String dateText(LocalDate date) {
        return date == null ? null : date.toString();
    }

    private static String moneyText(BigDecimal amount) {
        return amount == null ? null : amount.toPlainString();
    }

    private static void setNullableText(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private static void createParentFolder(String file) {
        Path parent = Paths.get(file).toAbsolutePath().getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not create the database folder: " + parent, e);
        }
    }

    /** Turns an SQLException into a clear message for the user. */
    private IllegalStateException fail(String action, SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage();
        if (message.contains("users.username")) {
            return new IllegalStateException("That username is already taken.", e);
        }
        if (message.contains("monthly_bills.bill_month")) {
            return new IllegalStateException("A bill for that month and year already exists.", e);
        }
        if (message.contains("vpn_subscriptions.member_id")) {
            return new IllegalStateException("This member already has a VPN subscription.", e);
        }
        if (message.contains("FOREIGN KEY")) {
            return new IllegalStateException("That record is linked to other data, so it cannot be changed or deleted.", e);
        }
        return new IllegalStateException("Database error while " + action + ": " + message, e);
    }
}
