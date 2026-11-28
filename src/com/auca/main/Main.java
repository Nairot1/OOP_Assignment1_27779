package com.auca.main;

import com.auca.exceptions.ValidationException;

/**
 * Tax Administration Management System (TAMS) - console application.
 * TEACHING SIMULATION: every rate, deadline, amount and threshold is fictional
 * and must not be presented as official tax law.
 */
public class Main {

    private static void printMenu() {
        System.out.println();
        System.out.println("================ TAX ADMINISTRATION MANAGEMENT ================");
        System.out.println(" 1 Register Individual Taxpayer     12 Record Tax Payment");
        System.out.println(" 2 Register Corporate Taxpayer      13 Calculate / Record Penalty");
        System.out.println(" 3 Register Revenue Officer         14 Request / Approve Refund");
        System.out.println(" 4 Register Tax Type                15 Request / Issue Tax Clearance");
        System.out.println(" 5 Create Tax Obligation            16 Search Record by ID / TIN");
        System.out.println(" 6 File Tax Declaration             17 Update Eligible Record");
        System.out.println(" 7 Assess Declaration               18 View Taxpayer Statement");
        System.out.println(" 8 Confirm Assessment               19 View Outstanding Balances");
        System.out.println(" 9 View All Records                 20 View Tax Reports");
        System.out.println("10 View Declaration History         21 Demonstrate Polymorphism");
        System.out.println("11 View Assessment History           0 Exit");
        System.out.println("(Fictional teaching simulation - not official tax law)");
    }

    private static void dispatch(int option) throws ValidationException {
        switch (option) {
            case 1: report("Individual taxpayer", Forms.individual(null)); break;
            case 2: report("Corporate taxpayer", Forms.corporate(null)); break;
            case 3: report("Revenue officer", Forms.officer(null)); break;
            case 4: report("Tax type", Forms.taxType(null)); break;
            case 5: report("Tax obligation", Forms.obligation(null)); break;
            case 6: report("Tax declaration", Forms.declaration(null)); break;
            case 7: Operations.assessMenu(); break;
            case 8: Operations.confirmAssessment(); break;
            case 9: Operations.viewAll(); break;
            case 10: Operations.declarationHistory(); break;
            case 11: Operations.assessmentHistory(); break;
            case 12: report("Tax payment", Forms.payment()); break;
            case 13: report("Penalty", Forms.penalty()); break;
            case 14: Operations.refundMenu(); break;
            case 15: Operations.clearanceMenu(); break;
            case 16: Operations.search(); break;
            case 17: Operations.update(); break;
            case 18: Operations.statement(); break;
            case 19: Operations.outstanding(); break;
            case 20: Operations.reports(); break;
            case 21: Operations.polymorphism(); break;
            default: break;
        }
    }

    private static void report(String what, String key) {
        if (key != null) {
            System.out.println("  " + what + " '" + key + "' is stored.");
        }
    }

    public static void main(String[] args) {
        System.out.println("Welcome to TAMS - Tax Administration Management System");
        while (true) {
            printMenu();
            String raw = Input.line("Select option: ").trim();
            int option;
            try {
                option = Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                System.out.println("  ! '" + raw + "' is not a valid menu option. Enter a number from 0 to 21.");
                continue;
            }
            if (option == 0) {
                System.out.println("Goodbye. (All data lives in memory only and is now discarded.)");
                return;
            }
            if (option < 0 || option > 21) {
                System.out.println("  ! Unknown menu option " + option + ". Enter a number from 0 to 21.");
                continue;
            }
            try {
                dispatch(option);
            } catch (ValidationException e) {
                System.out.println("  ! " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("  ! Unexpected problem (" + e.getClass().getSimpleName()
                        + "). No data was lost; returning to the menu.");
            }
        }
    }
}
