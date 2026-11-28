package com.netshare.cli;

import java.util.Scanner;

import com.netshare.service.AuthService;
import com.netshare.service.BillingService;
import com.netshare.service.DatabaseManager;

/**
 * ConsoleApp - TEMPORARY text menu used to run and test the system before the web
 * interface exists. It is the only place that prints to or reads from the console.
 * Later, the web layer will call the same service classes instead.
 *
 * Owner: console-app branch.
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

    /** Main loop: login screen, then the menu that matches the user's role. */
    public void start() {
        System.out.println("NetShare console - not implemented yet");
        // TODO: show the login screen; after a successful login show the Admin, Moderator
        //       or Member menu (use the User methods getRoleName() and canXxx()); log out
        //       and return to the login screen; add an "Exit" option.
    }

    // TODO: private methods such as showLoginScreen(), showAdminMenu(...),
    //       showModeratorMenu(...), showMemberMenu(...)
}
