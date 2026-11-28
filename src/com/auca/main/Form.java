package com.auca.main;

import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;

/**
 * Generic four-step smart form:
 *   (1) identification / prerequisite, (2) entity details,
 *   (3) validation / calculations, (4) review / save.
 * Every field shows its Java type, range and format. BACK returns to the
 * previous step, CANCEL discards everything, a field number edits that field.
 * Values are kept inside the Form, so nested "register prerequisite" forms
 * never lose what was already typed. Nothing touches the Store until SAVE.
 */
final class Form {
    /** Validates and normalises one raw input. */
    interface Check { String check(String raw) throws ValidationException; }

    /** Step-3 calculations / cross-record validation. */
    interface Hook { void run(Form f) throws ValidationException; }

    /** Step-4 persistence; must be all-or-nothing. */
    interface Saver { void save(Form f) throws ValidationException; }

    /** Registers a missing prerequisite; returns its key or null if cancelled. */
    interface Prereq { String register(int kind); }

    private static final int MAX = 20;
    private static final int OK = 0;
    private static final int BACK = 1;
    private static final int CANCEL = 2;

    private final String title;
    private final String[] stepTitles;
    private final String[] label = new String[MAX];
    private final String[] hint = new String[MAX];
    private final String[] val = new String[MAX];
    private final Check[] check = new Check[MAX];
    private final int[] step = new int[MAX];
    private final int[] prereqKind = new int[MAX];
    private final boolean[] optional = new boolean[MAX];
    private final boolean[] filled = new boolean[MAX];
    private final boolean[] locked = new boolean[MAX];
    private final boolean[] computed = new boolean[MAX];
    private int n;
    private Hook hook;
    private Prereq prereq = Forms::register;
    private boolean quiet;

    Form(String title, String[] stepTitles) {
        this.title = title;
        this.stepTitles = stepTitles;
    }

    // ------------------------------------------------------------ builder
    Form add(String lbl, String hnt, int stp, Check c) {
        label[n] = lbl;
        hint[n] = hnt;
        step[n] = stp;
        check[n] = c;
        val[n] = "";
        n++;
        return this;
    }

    Form optional() { optional[n - 1] = true; return this; }
    Form computed() { computed[n - 1] = true; return this; }
    Form prereq(int kind) { prereqKind[n - 1] = kind; return this; }
    Form hook(Hook h) { this.hook = h; return this; }

    Form lock(int... fields) {
        for (int f : fields) {
            locked[f - 1] = true;
        }
        return this;
    }

    void preset(int i, String v) {
        val[i - 1] = v == null ? "" : v;
        filled[i - 1] = true;
    }

    String get(int i) { return val[i - 1]; }

    void setComputed(int i, String v) {
        val[i - 1] = v;
        filled[i - 1] = true;
    }

    /** Hook output that is hidden while the form silently recalculates. */
    void say(String s) {
        if (!quiet) {
            System.out.println("|   " + s);
        }
    }

    /** Re-runs every field check (uniqueness, existence, eligibility) - used at SAVE time. */
    void revalidate() throws ValidationException {
        for (int i = 0; i < n; i++) {
            if (computed[i] || (optional[i] && val[i].isEmpty())) {
                continue;
            }
            try {
                val[i] = check[i].check(val[i]);
            } catch (ValidationException e) {
                e.setFieldIndex(i + 1);
                throw e;
            } catch (RuntimeException e) {
                throw new ValidationException("Field " + (i + 1) + " (" + label[i] + ") has an invalid value.", i + 1);
            }
        }
    }

    // ------------------------------------------------------------ display
    private String rowLabel(int i) {
        return String.format("%02d %-22s [%s]", i + 1, label[i], hint[i]);
    }

    private String shown(int i) {
        if (!filled[i]) {
            return computed[i] ? "(calculated automatically)" : "_";
        }
        String v = val[i].isEmpty() ? "(none)" : val[i];
        return v + (locked[i] ? "   [locked]" : "");
    }

    private String row(int i) {
        return rowLabel(i) + " : " + shown(i);
    }

    private void header(String stepLine) {
        System.out.println();
        System.out.println("+------------------ " + title + " ------------------+");
        System.out.println("| " + stepLine);
    }

    private boolean canEdit(int i) {
        return !locked[i] && !computed[i];
    }

    // ------------------------------------------------------------ flow
    /** @return true when the record was saved, false when the form was cancelled. */
    boolean run(Saver saver) {
        int s = 1;
        while (true) {
            if (s <= 3) {
                int r = doStep(s);
                if (r == 0) {
                    System.out.println("  Form cancelled. Nothing was saved and nothing was changed.");
                    return false;
                }
                s = Math.max(1, s + r);
            } else {
                int r = review(saver);
                if (r == 1) {
                    return true;
                }
                if (r == 0) {
                    System.out.println("  Form cancelled. Nothing was saved and nothing was changed.");
                    return false;
                }
                s = 3;
            }
        }
    }

    /** @return +1 next, -1 back, 0 cancel */
    private int doStep(int s) {
        while (true) {
            header("STEP " + s + " OF 4 - " + stepTitles[s - 1]);
            quiet = false;
            if (s == 3 && hook != null) {
                try {
                    hook.run(this);
                } catch (ValidationException e) {
                    System.out.println("  ! " + e.getMessage());
                    int fi = e.getFieldIndex();
                    if (fi >= 1 && fi <= n && canEdit(fi - 1)) {
                        int pr = promptField(fi - 1);
                        if (pr == CANCEL) return 0;
                        if (pr == BACK) return -1;
                        continue;
                    }
                    String c = Input.line("  [1] RETRY   [2] BACK   [0] CANCEL : ").trim();
                    if (c.equals("0")) return 0;
                    if (c.equals("2")) return -1;
                    continue;
                }
            }
            for (int i = 0; i < n; i++) {
                if (step[i] != s) {
                    continue;
                }
                if (filled[i] || computed[i]) {
                    System.out.println("| " + row(i));
                    continue;
                }
                int pr = promptField(i);
                if (pr == CANCEL) return 0;
                if (pr == BACK) {
                    if (s == 1) {
                        System.out.println("  Already at the first step.");
                        i--;
                        continue;
                    }
                    return -1;
                }
            }
            while (true) {
                String c = Input.line("| NEXT / BACK / CANCEL (or a field number to edit): ").trim().toUpperCase();
                if (c.equals("NEXT")) return 1;
                if (c.equals("CANCEL")) return 0;
                if (c.equals("BACK")) {
                    if (s == 1) {
                        System.out.println("  Already at the first step.");
                        continue;
                    }
                    return -1;
                }
                int idx;
                try {
                    idx = Integer.parseInt(c) - 1;
                } catch (NumberFormatException e) {
                    System.out.println("  ! Type NEXT, BACK, CANCEL or a field number.");
                    continue;
                }
                if (idx < 0 || idx >= n || step[idx] != s) {
                    System.out.println("  ! That field number is not on this step.");
                    continue;
                }
                if (!canEdit(idx)) {
                    System.out.println("  ! That field is locked or calculated automatically.");
                    continue;
                }
                int pr = promptField(idx);
                if (pr == CANCEL) return 0;
                if (pr == BACK && s > 1) return -1;
                break; // redraw the step with the corrected value
            }
        }
    }

    private int review(Saver saver) {
        while (true) {
            header("STEP 4 OF 4 - " + stepTitles[3] + " (REVIEW ALL " + n + " FIELDS)");
            for (int i = 0; i < n; i++) {
                System.out.println("| " + row(i));
            }
            String c = Input.line("| [1] SAVE   [2] EDIT FIELD   [3] BACK   [0] CANCEL : ").trim();
            if (c.equals("0")) return 0;
            if (c.equals("3")) return -1;
            if (c.equals("2")) {
                String num = Input.line("  Field number to edit: ").trim();
                int idx;
                try {
                    idx = Integer.parseInt(num) - 1;
                } catch (NumberFormatException e) {
                    System.out.println("  ! '" + num + "' is not a field number.");
                    continue;
                }
                if (idx < 0 || idx >= n) {
                    System.out.println("  ! No such field.");
                    continue;
                }
                if (!canEdit(idx)) {
                    System.out.println("  ! That field is locked or calculated automatically.");
                    continue;
                }
                if (promptField(idx) == CANCEL) return 0;
                recalc();
                continue;
            }
            if (c.equals("1")) {
                try {
                    quiet = true;
                    revalidate();
                    if (hook != null) {
                        hook.run(this);
                    }
                    saver.save(this);
                    quiet = false;
                    System.out.println("  OK: record saved successfully.");
                    return 1;
                } catch (ValidationException e) {
                    quiet = false;
                    System.out.println("  ! NOT SAVED: " + e.getMessage());
                    int fi = e.getFieldIndex();
                    if (fi >= 1 && fi <= n && canEdit(fi - 1)) {
                        if (promptField(fi - 1) == CANCEL) return 0;
                        recalc();
                    }
                } catch (RuntimeException e) {
                    quiet = false;
                    System.out.println("  ! NOT SAVED: unexpected problem (" + e.getClass().getSimpleName()
                            + "). No data was changed.");
                }
                continue;
            }
            System.out.println("  ! Unknown option. Choose 1, 2, 3 or 0.");
        }
    }

    /** After an edit in the review step, silently refresh computed fields. */
    private void recalc() {
        if (hook == null) {
            return;
        }
        try {
            quiet = true;
            hook.run(this);
        } catch (ValidationException e) {
            System.out.println("  ! Note: " + e.getMessage());
        } finally {
            quiet = false;
        }
    }

    /** Prompts one field until it is valid. Typing BACK or CANCEL leaves the field. */
    private int promptField(int i) {
        while (true) {
            String raw = Input.line("| " + rowLabel(i) + " : ");
            String u = raw.trim().toUpperCase();
            if (u.equals("BACK")) return BACK;
            if (u.equals("CANCEL")) return CANCEL;
            if (u.isEmpty() && optional[i]) {
                val[i] = "";
                filled[i] = true;
                return OK;
            }
            try {
                val[i] = check[i].check(raw);
                filled[i] = true;
                return OK;
            } catch (RecordNotFoundException e) {
                System.out.println("  ! " + e.getMessage());
                if (prereqKind[i] > 0 && prereq != null) {
                    String c = Input.line("  [1] Register prerequisite now   [0] Cancel and re-enter : ").trim();
                    if (c.equals("1")) {
                        String key = prereq.register(prereqKind[i]);
                        if (key != null) {
                            try {
                                val[i] = check[i].check(key);
                                filled[i] = true;
                                System.out.println("  Prerequisite saved - resuming this form with '" + val[i] + "'.");
                                return OK;
                            } catch (ValidationException e2) {
                                System.out.println("  ! " + e2.getMessage());
                            }
                        } else {
                            System.out.println("  Prerequisite not registered - back to " + label[i] + ".");
                        }
                    }
                }
            } catch (ValidationException e) {
                System.out.println("  ! " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("  ! Invalid value for " + label[i] + ". Please try again.");
            }
        }
    }
}
