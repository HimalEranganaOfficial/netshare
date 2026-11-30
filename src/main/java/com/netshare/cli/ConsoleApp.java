package com.netshare.cli;

import java.io.Console;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

import com.netshare.data.MonthlyBill;
import com.netshare.data.Payment;
import com.netshare.data.VpnSubscription;
import com.netshare.service.AuthService;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;
import com.netshare.user.Admin;
import com.netshare.user.Member;
import com.netshare.user.Moderator;
import com.netshare.user.Role;
import com.netshare.user.User;

/**
 * ConsoleApp - TEMPORARY text menu used to run and test the system before the web
 * interface exists. It is the only place that prints to or reads from the console.
 * Later, the web layer will call the same service classes instead.
 *
 * Every menu item calls a method that belongs to a teammate's class. If that method is
 * still a stub (UnsupportedOperationException), the menu prints which method is missing
 * and carries on, so the app works a little more with every merged pull request.
 */
public class ConsoleApp {

    private final DatabaseManager databaseManager;
    private final AuthService authService;
    private final BillingService billingService;
    private final Scanner scanner = new Scanner(System.in);

    public ConsoleApp(DatabaseManager databaseManager, AuthService authService,
                      BillingService billingService) {
        this.databaseManager = databaseManager;
        this.authService = authService;
        this.billingService = billingService;
    }

    /** Details typed in when a first account is created. */
    private record AccountDetails(String fullName, String username, String phone, String password) { }

    // =====================================================================
    //  Start, first-run setup, login
    // =====================================================================

    /** Main loop: first-run setup, login screen, then the menu that matches the user's role. */
    public void start() {
        try {
            System.out.println("Database ready. Users in the database: " + databaseManager.countUsers());

            if (databaseManager.countUsers() == 0 && !runFirstTimeSetup()) {
                return;
            }

            boolean running = true;
            while (running) {
                System.out.println("\n=== NetShare ===");
                System.out.println("1. Log in");
                System.out.println("0. Exit");
                switch (readInt("Choose: ")) {
                    case 1 -> loginAndRunSession();
                    case 0 -> running = false;
                    default -> System.out.println("Invalid choice.");
                }
            }
            System.out.println("Goodbye!");
        } catch (NoSuchElementException e) {
            System.out.println("\nInput closed. Goodbye!");
        }
    }

    /** Creates the first Admin and Moderator. Returns false if it could not be done. */
    private boolean runFirstTimeSetup() {
        System.out.println("\nNo users found, so this is the first run.");
        System.out.println("Let's create the first two accounts. The Admin adds all members later.");
        System.out.println("The Admin and the Moderator also share the monthly bill, like everyone else.");

        System.out.println("\n--- System Admin (owner of the router) ---");
        if (!createFirstAccount(Role.ADMIN)) {
            return false;
        }
        System.out.println("\n--- System Moderator (owner of the SIM card) ---");
        return createFirstAccount(Role.MODERATOR);
    }

    private boolean createFirstAccount(Role role) {
        while (true) {
            AccountDetails details = readAccountDetails();
            try {
                String hash = authService.hashPassword(details.password());
                User user = (role == Role.ADMIN)
                        ? new Admin(details.fullName(), details.username(), hash, details.phone())
                        : new Moderator(details.fullName(), details.username(), hash, details.phone());
                databaseManager.insertUser(user);
                System.out.println("Account created.");
                return true;
            } catch (UnsupportedOperationException e) {
                reportNotImplemented(e);
                System.out.println("The first accounts cannot be created until that method is written.");
                return false;
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage() + " Please try again.\n");
            }
        }
    }

    private AccountDetails readAccountDetails() {
        String fullName = readRequired("Full name: ");
        String username = readRequired("Username: ");
        String phone = readLine("Phone number: ");
        String password = readNewPassword();
        return new AccountDetails(fullName, username, phone, password);
    }

    private void loginAndRunSession() {
        String username = readRequired("Username: ");
        String password = readPassword("Password: ");

        User user;
        try {
            user = authService.login(username, password);
        } catch (UnsupportedOperationException e) {
            reportNotImplemented(e);
            return;
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            System.out.println("Login failed: " + e.getMessage());
            return;
        }
        if (user == null) {
            System.out.println("Wrong username or password.");
            return;
        }

        System.out.println("\nWelcome, " + user.getFullName() + " (" + roleTitle(user) + ")");
        if (user instanceof Admin admin) {
            adminMenu(admin);
        } else if (user instanceof Moderator moderator) {
            moderatorMenu(moderator);
        } else if (user instanceof Member member) {
            memberMenu(member);
        }
        attempt(authService::logout);
        System.out.println("Logged out.");
    }

    // =====================================================================
    //  Admin menu
    // =====================================================================

    private void adminMenu(Admin admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--- Admin menu ---");
            System.out.println(" 1. Add member");
            System.out.println(" 2. List everyone who shares the bill");
            System.out.println(" 3. Update member");
            System.out.println(" 4. Deactivate member");
            System.out.println(" 5. Record payment (any person)");
            System.out.println(" 6. Add VPN subscription");
            System.out.println(" 7. Renew VPN subscription");
            System.out.println(" 8. Cancel VPN subscription");
            System.out.println(" 9. Correct a bill");
            System.out.println("10. Report: monthly summary");
            System.out.println("11. Report: members with unpaid balances");
            System.out.println("12. Report: total collected");
            System.out.println("13. My own bill and payments");
            System.out.println(" 0. Log out");
            switch (readInt("Choose: ")) {
                case 1 -> attempt(() -> addMember(admin));
                case 2 -> attempt(this::listPeople);
                case 3 -> attempt(() -> updateMember(admin));
                case 4 -> attempt(() -> deactivateMember(admin));
                case 5 -> attempt(() -> recordPayment(admin));
                case 6 -> attempt(() -> addVpn(admin));
                case 7 -> attempt(() -> renewVpn(admin));
                case 8 -> attempt(() -> cancelVpn(admin));
                case 9 -> attempt(() -> correctBill(admin));
                case 10 -> attempt(() -> monthlySummary(admin));
                case 11 -> attempt(this::unpaidPeople);
                case 12 -> attempt(() -> totalCollected(admin));
                case 13 -> attempt(() -> myAccount(admin));
                case 0 -> loggedIn = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void addMember(Admin admin) {
        String fullName = readRequired("Full name: ");
        String username = readRequired("Username: ");
        String phone = readLine("Phone number: ");
        LocalDate joined = readDate("Joined date (yyyy-mm-dd, Enter = today): ", LocalDate.now());
        String password = readNewPassword();

        // "PENDING" is replaced by the real password hash inside Admin.addMember(...)
        Member member = new Member(fullName, username, "PENDING", phone, joined);
        admin.addMember(member, password, authService, databaseManager);
        System.out.println("Member added.");
    }

    private void listPeople() {
        List<User> people = databaseManager.findAllBillPayers();
        if (people.isEmpty()) {
            System.out.println("Nobody has been added yet.");
            return;
        }
        printPeopleTable(people);
    }

    private void updateMember(Admin admin) {
        Member member = chooseMember(false);
        if (member == null) {
            return;
        }
        String name = readLine("Full name [" + member.getFullName() + "] (Enter = keep): ");
        if (!name.isBlank()) {
            member.setFullName(name);
        }
        String phone = readLine("Phone [" + member.getPhoneNumber() + "] (Enter = keep): ");
        if (!phone.isBlank()) {
            member.setPhoneNumber(phone);
        }
        admin.updateMember(member, databaseManager);
        System.out.println("Member updated.");
    }

    private void deactivateMember(Admin admin) {
        Member member = chooseMember(true);
        if (member == null) {
            return;
        }
        if (confirm("Deactivate " + member.getFullName() + "? Their payment history is kept. (y/n): ")) {
            admin.deactivateMember(member.getUserId(), databaseManager);
            System.out.println("Member deactivated.");
        }
    }

    private void recordPayment(Admin admin) {
        User payer = choosePayer();
        if (payer == null) {
            return;
        }
        BigDecimal amount = readMoney("Amount paid (Rs.): ");
        LocalDate date = readDate("Payment date (yyyy-mm-dd, Enter = today): ", LocalDate.now());
        String method = emptyToNull(readLine("Method (e.g. Cash, Bank transfer): "));
        String note = emptyToNull(readLine("Note (optional): "));

        admin.recordPayment(payer.getUserId(), amount, date, method, note, databaseManager);
        System.out.println("Payment recorded: " + rs(amount) + " from " + payer.getFullName() + " on " + date + ".");
    }

    private void addVpn(Admin admin) {
        Member member = chooseMember(true);
        if (member == null) {
            return;
        }
        String label = readRequired("V2Ray config label (e.g. kasun-phone): ");
        LocalDate start = readDate("Start date (yyyy-mm-dd, Enter = today): ", LocalDate.now());
        LocalDate expiry = readDate("Expiry date (yyyy-mm-dd): ", null);

        admin.addVpnSubscription(member.getUserId(), label, start, expiry, databaseManager);
        System.out.println("VPN subscription added for " + member.getFullName() + ".");
    }

    private void renewVpn(Admin admin) {
        Member member = chooseMember(false);
        if (member == null) {
            return;
        }
        VpnSubscription sub = member.getVpnSubscription();
        if (sub == null) {
            System.out.println(member.getFullName() + " is not a VPN customer.");
            return;
        }
        System.out.println("Current: " + sub.getConfigLabel() + ", " + sub.getStatus() + ", expires " + sub.getExpiryDate());
        LocalDate newExpiry = readDate("New expiry date (yyyy-mm-dd): ", null);

        admin.renewVpnSubscription(member.getUserId(), newExpiry, databaseManager);
        System.out.println("VPN subscription renewed.");
    }

    private void cancelVpn(Admin admin) {
        Member member = chooseMember(false);
        if (member == null) {
            return;
        }
        if (member.getVpnSubscription() == null) {
            System.out.println(member.getFullName() + " is not a VPN customer.");
            return;
        }
        if (confirm("Cancel the VPN subscription of " + member.getFullName() + "? (y/n): ")) {
            admin.cancelVpnSubscription(member.getUserId(), databaseManager);
            System.out.println("VPN subscription cancelled.");
        }
    }

    private void correctBill(Admin admin) {
        List<MonthlyBill> bills = databaseManager.findAllBills();
        if (bills.isEmpty()) {
            System.out.println("No bills have been entered yet.");
            return;
        }
        printBillTable(bills);
        int billId = readInt("Bill ID to correct (0 = cancel): ");
        if (billId == 0) {
            return;
        }
        BigDecimal newTotal = readMoney("Correct total amount (Rs.): ");
        admin.correctBill(billId, newTotal, billingService);
        System.out.println("Bill corrected.");
    }

    private void monthlySummary(Admin admin) {
        int month = readIntInRange("Month (1-12): ", 1, 12);
        int year = readIntInRange("Year: ", 2000, 2100);

        List<BillingService.MemberSummaryRow> rows = admin.viewMonthlySummary(month, year, billingService);
        System.out.println("\nSummary for " + monthName(month) + " " + year);
        if (rows == null || rows.isEmpty()) {
            System.out.println("No data for that month.");
            return;
        }
        System.out.printf("%-24s %-16s %-16s %-16s%n", "Member", "Share", "Paid", "Balance");
        for (BillingService.MemberSummaryRow row : rows) {
            System.out.printf("%-24s %-16s %-16s %-16s%n",
                    row.memberName(), rs(row.share()), rs(row.paid()), rs(row.balance()));
        }
    }

    private void unpaidPeople() {
        List<User> unpaid = billingService.getUsersWithUnpaidBalances();
        if (unpaid.isEmpty()) {
            System.out.println("Nobody owes money.");
            return;
        }
        System.out.printf("%-24s %-11s %-16s%n", "Name", "Role", "Still to pay");
        for (User person : unpaid) {
            System.out.printf("%-24s %-11s %-16s%n", person.getFullName(), person.getRole(),
                    rs(billingService.calculateBalance(person)));
        }
    }

    private void totalCollected(Admin admin) {
        System.out.println("Total collected so far: " + rs(admin.viewTotalCollected(billingService)));
    }

    // =====================================================================
    //  Moderator menu
    // =====================================================================

    private void moderatorMenu(Moderator moderator) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--- Moderator menu ---");
            System.out.println("1. Enter monthly bill");
            System.out.println("2. View bill history");
            System.out.println("3. My own bill and payments");
            System.out.println("0. Log out");
            switch (readInt("Choose: ")) {
                case 1 -> attempt(() -> enterBill(moderator));
                case 2 -> attempt(() -> billHistory(moderator));
                case 3 -> attempt(() -> myAccount(moderator));
                case 0 -> loggedIn = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void enterBill(Moderator moderator) {
        int month = readIntInRange("Month (1-12): ", 1, 12);
        int year = readIntInRange("Year: ", 2000, 2100);
        BigDecimal total = readMoney("Total bill amount (Rs.): ");

        MonthlyBill bill = moderator.enterMonthlyBill(month, year, total, billingService);
        System.out.println("Bill saved" + (bill == null ? "." : ": " + describeBill(bill)));
    }

    private void billHistory(Moderator moderator) {
        List<MonthlyBill> bills = moderator.viewBillHistory(databaseManager);
        if (bills == null || bills.isEmpty()) {
            System.out.println("No bills have been entered yet.");
            return;
        }
        printBillTable(bills);
    }

    // =====================================================================
    //  Member menu (view only)
    // =====================================================================

    private void memberMenu(Member member) {
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n--- Member menu ---");
            System.out.println("1. My profile");
            System.out.println("2. My monthly bills");
            System.out.println("3. My payment history");
            System.out.println("4. Total paid and balance");
            System.out.println("0. Log out");
            switch (readInt("Choose: ")) {
                case 1 -> attempt(() -> System.out.println(member.displayProfile()));
                case 2 -> attempt(() -> myBills(member));
                case 3 -> attempt(() -> myPayments(member));
                case 4 -> attempt(() -> myBalance(member));
                case 0 -> loggedIn = false;
                default -> System.out.println("Invalid choice.");
            }
        }
    }

    private void myBills(Member member) {
        List<MonthlyBill> bills = member.viewMonthlyBills(databaseManager);
        if (bills == null || bills.isEmpty()) {
            System.out.println("No bills for you yet.");
            return;
        }
        printBillTable(bills);
    }

    private void myPayments(Member member) {
        List<Payment> payments = member.viewPaymentHistory(databaseManager);
        if (payments == null || payments.isEmpty()) {
            System.out.println("No payments recorded yet.");
            return;
        }
        printPaymentTable(payments);
    }

    private void myBalance(Member member) {
        printBalance(member.viewTotalPaid(billingService), member.viewBalance(billingService));
    }

    // =====================================================================
    //  The Admin and the Moderator share the bill too
    // =====================================================================

    /** Own bills, payments and balance of the logged-in Admin or Moderator. */
    private void myAccount(User user) {
        YearMonth start = billingService.getBillingStart(user);
        System.out.println("\n" + user.getFullName() + " - sharing the bill since " + sharingSince(user));

        List<MonthlyBill> mine = new ArrayList<>();
        for (MonthlyBill bill : databaseManager.findAllBills()) {
            if (!YearMonth.of(bill.getBillYear(), bill.getBillMonth()).isBefore(start)) {
                mine.add(bill);
            }
        }
        if (mine.isEmpty()) {
            System.out.println("No bills for you yet.");
        } else {
            printBillTable(mine);
        }

        System.out.println();
        List<Payment> payments = databaseManager.findPaymentsByMember(user.getUserId());
        if (payments.isEmpty()) {
            System.out.println("No payments recorded yet.");
        } else {
            printPaymentTable(payments);
        }

        System.out.println();
        printBalance(billingService.calculateTotalPaid(user), billingService.calculateBalance(user));
    }

    // =====================================================================
    //  Printing helpers
    // =====================================================================

    private void printPaymentTable(List<Payment> payments) {
        System.out.printf("%-12s %-16s %-16s %s%n", "Date", "Amount", "Method", "Note");
        for (Payment p : payments) {
            System.out.printf("%-12s %-16s %-16s %s%n", p.getPaymentDate(), rs(p.getAmountPaid()),
                    nullToDash(p.getPaymentMethod()), nullToDash(p.getNote()));
        }
    }

    private void printBalance(BigDecimal paid, BigDecimal balance) {
        System.out.println("Total paid: " + rs(paid));
        if (balance.signum() > 0) {
            System.out.println("Still to pay: " + rs(balance));
        } else if (balance.signum() < 0) {
            System.out.println("Paid in advance: " + rs(balance.negate()));
        } else {
            System.out.println("Nothing to pay. You are all settled.");
        }
    }

    /** The date from which a person shares the bill (members: joined date, staff: account created). */
    private LocalDate sharingSince(User user) {
        return (user instanceof Member member) ? member.getJoinedDate() : user.getCreatedDate();
    }

    private void printPeopleTable(List<User> people) {
        System.out.printf("%-4s %-22s %-10s %-14s %-13s %-7s %-12s %s%n",
                "ID", "Name", "Role", "Username", "Phone", "Active", "Since", "VPN");
        for (User u : people) {
            String vpn = "-";
            if (u instanceof Member m && m.getVpnSubscription() != null) {
                vpn = m.getVpnSubscription().getStatus().toString();
            }
            System.out.printf("%-4d %-22s %-10s %-14s %-13s %-7s %-12s %s%n",
                    u.getUserId(), u.getFullName(), u.getRole(), u.getUsername(), nullToDash(u.getPhoneNumber()),
                    u.isActive() ? "yes" : "no", sharingSince(u), vpn);
        }
    }

    private void printMemberTable(List<Member> members) {
        System.out.printf("%-4s %-22s %-14s %-13s %-7s %-12s %s%n",
                "ID", "Name", "Username", "Phone", "Active", "Joined", "VPN");
        for (Member m : members) {
            VpnSubscription sub = m.getVpnSubscription();
            System.out.printf("%-4d %-22s %-14s %-13s %-7s %-12s %s%n",
                    m.getUserId(), m.getFullName(), m.getUsername(), nullToDash(m.getPhoneNumber()),
                    m.isActive() ? "yes" : "no", m.getJoinedDate(), sub == null ? "-" : sub.getStatus());
        }
    }

    private void printBillTable(List<MonthlyBill> bills) {
        System.out.printf("%-4s %-18s %-16s %-16s %s%n", "ID", "Month", "Total", "Share each", "Members");
        for (MonthlyBill b : bills) {
            System.out.printf("%-4d %-18s %-16s %-16s %d%n", b.getBillId(),
                    monthName(b.getBillMonth()) + " " + b.getBillYear(),
                    rs(b.getTotalAmount()), rs(b.getSharePerMember()), b.getActiveMemberCount());
        }
    }

    /** Our own bill text, so the console does not depend on MonthlyBill.toString(). */
    private String describeBill(MonthlyBill b) {
        return monthName(b.getBillMonth()) + " " + b.getBillYear() + " - " + rs(b.getTotalAmount())
                + " (" + rs(b.getSharePerMember()) + " each for " + b.getActiveMemberCount() + " members)";
    }

    private String monthName(int month) {
        return Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    private String rs(BigDecimal amount) {
        return amount == null ? "-" : String.format(Locale.ENGLISH, "Rs. %,.2f", amount);
    }

    /** Blank input is stored as NULL in the database, not as an empty text. */
    private String emptyToNull(String text) {
        return (text == null || text.isBlank()) ? null : text;
    }

    private String nullToDash(String text) {
        return (text == null || text.isBlank()) ? "-" : text;
    }

    private String roleTitle(User user) {
        try {
            return user.getRoleName();
        } catch (UnsupportedOperationException e) {
            return user.getRole().name();     // getRoleName() is not written yet
        }
    }

    // =====================================================================
    //  Choosing and error handling
    // =====================================================================

    /** Shows everyone who shares the bill and lets the user pick one by ID. Returns null if cancelled. */
    private User choosePayer() {
        List<User> people = databaseManager.findAllBillPayers();
        if (people.isEmpty()) {
            System.out.println("Nobody has been added yet.");
            return null;
        }
        printPeopleTable(people);
        int id = readInt("Person ID (0 = cancel): ");
        if (id == 0) {
            return null;
        }
        for (User person : people) {
            if (person.getUserId() == id) {
                return person;
            }
        }
        System.out.println("There is no person with that ID.");
        return null;
    }

    /** Shows the members and lets the user pick one by ID. Returns null if cancelled. */
    private Member chooseMember(boolean activeOnly) {
        List<Member> members = activeOnly ? databaseManager.findActiveMembers() : databaseManager.findAllMembers();
        if (members.isEmpty()) {
            System.out.println("No members found.");
            return null;
        }
        printMemberTable(members);
        int id = readInt("Member ID (0 = cancel): ");
        if (id == 0) {
            return null;
        }
        for (Member member : members) {
            if (member.getUserId() == id) {
                return member;
            }
        }
        System.out.println("There is no member with that ID.");
        return null;
    }

    /** Runs one menu action. A mistake or a missing feature never crashes the program. */
    private void attempt(Runnable action) {
        try {
            action.run();
        } catch (UnsupportedOperationException e) {
            reportNotImplemented(e);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void reportNotImplemented(UnsupportedOperationException e) {
        StackTraceElement[] trace = e.getStackTrace();
        String where = "a method";
        if (trace.length > 0) {
            String className = trace[0].getClassName();
            where = className.substring(className.lastIndexOf('.') + 1) + "." + trace[0].getMethodName() + "()";
        }
        System.out.println("[Not implemented yet] " + where + " is still a stub. Its owner has not finished it.");
    }

    // =====================================================================
    //  Input helpers
    // =====================================================================

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String readRequired(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("This cannot be empty.");
        }
    }

    private int readInt(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private int readIntInRange(String prompt, int min, int max) {
        while (true) {
            int value = readInt(prompt);
            if (value >= min && value <= max) {
                return value;
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private BigDecimal readMoney(String prompt) {
        while (true) {
            String text = readLine(prompt).replace(",", "");
            try {
                BigDecimal value = new BigDecimal(text);
                if (value.signum() > 0) {
                    return value;
                }
                System.out.println("The amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter an amount like 3000 or 3000.50.");
            }
        }
    }

    /** Reads a date. If defaultValue is not null, pressing Enter uses it; otherwise a date is required. */
    private LocalDate readDate(String prompt, LocalDate defaultValue) {
        while (true) {
            String text = readLine(prompt);
            if (text.isEmpty() && defaultValue != null) {
                return defaultValue;
            }
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Please type the date like 2026-11-28.");
            }
        }
    }

    private boolean confirm(String prompt) {
        String text = readLine(prompt).toLowerCase(Locale.ENGLISH);
        return text.equals("y") || text.equals("yes");
    }

    /** Asks for a password twice. Note: this is only a UI check; AuthService does the real hashing. */
    private String readNewPassword() {
        while (true) {
            String first = readPassword("Password (at least 6 characters): ");
            if (first.length() < 6) {
                System.out.println("The password is too short.");
                continue;
            }
            String second = readPassword("Repeat password: ");
            if (first.equals(second)) {
                return first;
            }
            System.out.println("The passwords do not match.");
        }
    }

    /** Hides the typing when the program runs in a real terminal; otherwise reads a normal line. */
    private String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] typed = console.readPassword(prompt);
            if (typed == null) {
                throw new NoSuchElementException("Input closed");
            }
            return new String(typed);
        }
        System.out.print(prompt);
        return scanner.nextLine();
    }
}
