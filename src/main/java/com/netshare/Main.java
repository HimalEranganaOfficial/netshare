package com.netshare;

/**
 * NetShare - Shared Internet Bill & VPN User Management System
 * BECS 12243 Group Project (Group 05)
 *
 * Entry point of the application. Main only creates the objects and starts the
 * user interface. It contains no business logic.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("NetShare - Shared Internet Bill & VPN User Management System");

        // TODO: enable these lines once DatabaseManager, AuthService, BillingService
        //       and ConsoleApp are implemented.
        // DatabaseManager db = DatabaseManager.getInstance();
        // AuthService auth = new AuthService(db);
        // BillingService billing = new BillingService(db);
        // new ConsoleApp(db, auth, billing).start();
    }
}
