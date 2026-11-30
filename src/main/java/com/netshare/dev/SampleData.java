package com.netshare.dev;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.data.VpnStatus;
import com.netshare.data.VpnSubscription;
import com.netshare.service.AuthService;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;
import com.netshare.user.Admin;
import com.netshare.user.Member;
import com.netshare.user.Moderator;
import com.netshare.user.User;

/**
 * SampleData - DEVELOPMENT TOOL. Fills an EMPTY database with fake but realistic data
 * so that the whole system can be tried out and demonstrated.
 *
 * How to use: stop the program, delete data/netshare.db, then run THIS class (click Run
 * above its main method). After that, start Main normally and log in.
 * Do not use it on the real database.
 *
 * The story: five people share an SLT-Mobitel bill of about Rs. 2,902.25 a month.
 * The Admin and the Moderator are two of the five. Shehan joined in April, so before
 * that the bill was shared by four. Bills are entered for January to October 2026 (the
 * November bill has not arrived yet, so you can enter it yourself as the Moderator).
 * Each bill arrives on the 26th and is paid in the same month, because the monthly
 * summary matches a payment to a month by the date it was paid.
 */
public class SampleData {

    /** The same password for every demo account. */
    public static final String DEMO_PASSWORD = "Test@1234";

    private static final BigDecimal USUAL_BILL = new BigDecimal("2902.25");
    private static final BigDecimal JUNE_BILL = new BigDecimal("3202.25");   // an assumed late fee that month

    private record Person(User user, YearMonth start, String method, int payDay) { }

    public static void main(String[] args) {
        DatabaseManager db = null;
        try {
            db = DatabaseManager.getInstance();
            load(db, new AuthService(db));
        } catch (IllegalStateException | UnsupportedOperationException e) {
            System.out.println("Sample data was NOT loaded: " + e.getMessage());
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }

    public static void load(DatabaseManager db, AuthService auth) {
        if (db.countUsers() > 0) {
            throw new IllegalStateException("The database already has data. Stop the program, "
                    + "delete the file data/netshare.db, then run SampleData again.");
        }
        String hash = auth.hashPassword(DEMO_PASSWORD);

        // ---- the five people who share the bill ----
        LocalDate jan = LocalDate.of(2026, 1, 5);
        LocalDate apr = LocalDate.of(2026, 4, 10);
        Admin himal = new Admin(0, "Himal Erangana", "himalerangana", hash, "0710000001", true, jan);
        Moderator nimesh = new Moderator(0, "A. Nimesh Hirantha", "nimesh2005", hash, "0710000002", true, jan);
        Member dinith = new Member(0, "Dinith Thadithya", "dinith123", hash, "0710000003", true, jan, jan);
        Member matheesha = new Member(0, "Matheesha", "matheesha", hash, "0710000004", true, jan, jan);
        Member shehan = new Member(0, "Shehan Vishmitha", "shehan", hash, "0710000005", true, apr, apr);
        for (User u : List.of(himal, nimesh, dinith, matheesha, shehan)) {
            db.insertUser(u);
        }

        // ---- VPN customers (Rs. 150 a month each is paid to the Admin; the system only tracks the subscription) ----
        db.insertVpnSubscription(new VpnSubscription(0, matheesha.getUserId(), "matheesha-phone",
                LocalDate.of(2026, 1, 10), LocalDate.of(2026, 12, 10), VpnStatus.ACTIVE));
        db.insertVpnSubscription(new VpnSubscription(0, shehan.getUserId(), "shehan-laptop",
                LocalDate.of(2026, 4, 15), LocalDate.of(2026, 12, 15), VpnStatus.ACTIVE));

        // ---- bills (January to October) and the payments for them ----
        List<Person> people = List.of(
                new Person(himal, YearMonth.from(jan), "Cash", 27),
                new Person(nimesh, YearMonth.from(jan), "Bank transfer", 28),
                new Person(dinith, YearMonth.from(jan), "Cash", 29),
                new Person(matheesha, YearMonth.from(jan), "Mobile wallet", 27),
                new Person(shehan, YearMonth.from(apr), "Bank transfer", 28));

        int bills = 0;
        int payments = 0;
        for (YearMonth ym = YearMonth.of(2026, 1); !ym.isAfter(YearMonth.of(2026, 10)); ym = ym.plusMonths(1)) {
            BigDecimal total = (ym.getMonthValue() == 6) ? JUNE_BILL : USUAL_BILL;
            int count = 0;
            for (Person p : people) {
                if (!ym.isBefore(p.start())) {
                    count++;
                }
            }
            BigDecimal share = total.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            // the bill message arrives on the 26th of the same month
            db.insertBill(new MonthlyBill(0, ym.getMonthValue(), ym.getYear(), total, count, share,
                    nimesh.getUserId(), ym.atDay(26)));
            bills++;

            for (Person p : people) {
                if (ym.isBefore(p.start())) {
                    continue;
                }
                BigDecimal amount = share;
                String note = null;
                boolean sep = ym.getMonthValue() == 9;
                boolean oct = ym.getMonthValue() == 10;
                switch (p.user().getUsername()) {
                    case "nimesh2005" -> { if (oct) { amount = BigDecimal.ZERO; } }                 // has not paid October yet
                    case "dinith123" -> {
                        if (sep) { amount = new BigDecimal("300.00"); note = "Part payment"; }   // paid only part of September
                        if (oct) { amount = BigDecimal.ZERO; }                                    // nothing for October yet
                    }
                    case "shehan" -> { if (oct) { amount = new BigDecimal("300.00"); note = "Part payment"; } }
                    case "matheesha" -> {                                                         // paid October and November together
                        if (oct) { amount = share.multiply(BigDecimal.valueOf(2)); note = "Paid October and November together"; }
                    }
                    default -> { }
                }
                if (amount.signum() > 0) {
                    db.insertPayment(new Payment(0, p.user().getUserId(), amount,
                            ym.atDay(Math.min(p.payDay(), ym.lengthOfMonth())), p.method(), himal.getUserId(), note));
                    payments++;
                }
            }
        }

        // ---- summary ----
        BillingService billing = new BillingService(db);
        System.out.println("Sample data loaded: 5 people, 2 VPN customers, " + bills + " bills, " + payments + " payments.");
        System.out.println("Every account has the password: " + DEMO_PASSWORD);
        System.out.println();
        System.out.printf("%-20s %-15s %-10s %s%n", "Name", "Username", "Role", "Balance");
        for (User u : db.findAllBillPayers()) {
            System.out.printf("%-20s %-15s %-10s %s%n", u.getFullName(), u.getUsername(), u.getRole(),
                    billing.calculateBalance(u).toPlainString());
        }
        System.out.println("(positive = still to pay, negative = paid in advance)");
    }
}