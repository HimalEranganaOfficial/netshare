package com.netshare;

import com.netshare.cli.ConsoleApp;
import com.netshare.service.AuthService;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;

/**
 * NetShare - Shared Internet Bill & VPN User Management System
 * BECS 12243 Group Project (Group 04)
 *
 * Entry point of the application. Main only creates the objects and starts the
 * user interface. It contains no business logic.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("NetShare - Shared Internet Bill & VPN User Management System");

        DatabaseManager db = null;
        try {
            db = DatabaseManager.getInstance();          // creates data/netshare.db on the first run
            AuthService auth = new AuthService(db);
            BillingService billing = new BillingService(db);

            new ConsoleApp(db, auth, billing).start();   // later: start the web server here instead
        } catch (IllegalStateException e) {
            System.out.println("NetShare could not start: " + e.getMessage());
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }
}