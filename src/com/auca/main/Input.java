package com.auca.main;

import java.util.Scanner;

/** The ONE shared Scanner of the whole application. Only nextLine() is ever used. */
final class Input {
    private static final Scanner SC = new Scanner(System.in);

    private Input() {
    }

    static String line(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!SC.hasNextLine()) {
            System.out.println();
            System.out.println("[End of input reached - exiting TAMS]");
            System.exit(0);
        }
        return SC.nextLine();
    }

    /** Reads an integer in [min,max]; re-prompts on blank, text or overflow. */
    static int choice(String prompt, int min, int max) {
        while (true) {
            String raw = line(prompt).trim();
            try {
                int v = Integer.parseInt(raw);
                if (v >= min && v <= max) {
                    return v;
                }
                System.out.println("  ! Unknown option. Choose a number from " + min + " to " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  ! Invalid number '" + raw + "'. Please enter digits only.");
            }
        }
    }

    static boolean yes(String prompt) {
        while (true) {
            String raw = line(prompt + " (YES/NO): ").trim().toUpperCase();
            if (raw.equals("YES") || raw.equals("Y")) {
                return true;
            }
            if (raw.equals("NO") || raw.equals("N")) {
                return false;
            }
            System.out.println("  ! Please answer YES or NO.");
        }
    }

    static String pause() {
        return line("  Press ENTER to continue...");
    }
}
