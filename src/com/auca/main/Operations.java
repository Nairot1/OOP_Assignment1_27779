package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.OverpaymentException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.UnauthorizedApprovalException;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import com.auca.taxtype.TaxType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Menu actions that are not entity forms: decisions, searches, reports, demonstrations. */
final class Operations {
    private Operations() {
    }

    // ============================================================ small helpers
    private static void title(String t) {
        System.out.println();
        System.out.println("==================== " + t + " ====================");
    }

    private static void section(String name, Identifiable[] a, int n) {
        System.out.println();
        System.out.println("-- " + name + " (" + n + ") --");
        if (n == 0) {
            System.out.println("  (none)");
            return;
        }
        for (int i = 0; i < n; i++) {
            System.out.println("  " + (i + 1) + ". " + ((Validatable) a[i]).getSummary());
        }
    }

    private static RegisteredTaxpayer askTaxpayer(String prompt) throws ValidationException {
        String key = Input.line(prompt).trim();
        RegisteredTaxpayer t = Store.taxpayerByKey(key);
        if (t == null) {
            throw new RecordNotFoundException("No registered taxpayer matches '" + key + "'.");
        }
        return t;
    }

    private static RevenueOfficer askOfficer() throws ValidationException {
        String staff = Input.line("  Officer staff number: ").trim();
        RevenueOfficer o = staff.isEmpty() ? null : Store.officerByStaff(staff);
        if (o == null) {
            throw new RecordNotFoundException("No revenue officer has staff number '" + staff + "'.");
        }
        return o;
    }

    // ============================================================ 9. view all records
    static void viewAll() {
        title("ALL RECORDS");
        section("Individual taxpayers", Store.ind, Store.nInd);
        section("Corporate taxpayers", Store.corp, Store.nCorp);
        section("Revenue officers", Store.off, Store.nOff);
        section("Tax types", Store.types, Store.nTypes);
        section("Tax obligations", Store.obl, Store.nObl);
        section("Tax declarations", Store.decl, Store.nDecl);
        section("Tax assessments", Store.asm, Store.nAsm);
        section("Tax payments", Store.pay, Store.nPay);
        section("Penalties", Store.pen, Store.nPen);
        section("Tax refunds", Store.ref, Store.nRef);
        section("Tax clearances", Store.clr, Store.nClr);
        System.out.println();
        System.out.println("Total records stored: " + Store.total());
    }

    // ============================================================ 10 / 11 histories
    static void declarationHistory() throws ValidationException {
        title("DECLARATION HISTORY");
        String key = Input.line("  Taxpayer TIN/ID (ENTER = all taxpayers): ").trim();
        RegisteredTaxpayer t = null;
        if (!key.isEmpty()) {
            t = Store.taxpayerByKey(key);
            if (t == null) {
                throw new RecordNotFoundException("No registered taxpayer matches '" + key + "'.");
            }
            System.out.println("  Taxpayer: " + t.getSummary());
        }
        int count = 0;
        for (int i = 0; i < Store.nDecl; i++) {
            TaxDeclaration d = Store.decl[i];
            if (t == null || d.getTaxpayer() == t) {
                System.out.println("  " + (++count) + ". " + d.getSummary() + (d.isLate() ? "  [filed late]" : ""));
            }
        }
        System.out.println(count == 0 ? "  (no declarations found)" : "  " + count + " declaration(s) listed.");
    }

    static void assessmentHistory() throws ValidationException {
        title("ASSESSMENT HISTORY");
        String key = Input.line("  Taxpayer TIN/ID (ENTER = all taxpayers): ").trim();
        RegisteredTaxpayer t = null;
        if (!key.isEmpty()) {
            t = Store.taxpayerByKey(key);
            if (t == null) {
                throw new RecordNotFoundException("No registered taxpayer matches '" + key + "'.");
            }
            System.out.println("  Taxpayer: " + t.getSummary());
        }
        int count = 0;
        for (int i = 0; i < Store.nAsm; i++) {
            TaxAssessment a = Store.asm[i];
            if (t == null || a.getTaxpayer() == t) {
                System.out.println("  " + (++count) + ". " + a.getSummary() + " | paid " + Rules.m(Finance.paid(a))
                        + " | outstanding " + Rules.m(Finance.outstanding(a)));
            }
        }
        System.out.println(count == 0 ? "  (no assessments found)" : "  " + count + " assessment(s) listed.");
    }

    // ============================================================ 7. assess / reject
    static void assessMenu() throws ValidationException {
        int c = Input.choice("  [1] Create assessment for a declaration   [2] Reject a declaration   [0] Back : ", 0, 2);
        if (c == 1) {
            Forms.assessment(null);
        } else if (c == 2) {
            String id = Input.line("  Declaration ID to reject: ").trim();
            TaxDeclaration d = Store.declaration(id);
            if (d == null) {
                throw new RecordNotFoundException("No declaration exists with ID '" + id + "'.");
            }
            d.printDetails();
            if (!(TaxDeclaration.FILED.equals(d.getStatus()) || TaxDeclaration.LATE.equals(d.getStatus()))) {
                throw new InvalidStatusTransitionException("A declaration that is " + d.getStatus()
                        + " cannot be rejected (only FILED or LATE ones can).");
            }
            if (Input.yes("  Reject declaration " + d.getDeclarationId() + "? It can then never be assessed")) {
                d.setStatus(TaxDeclaration.REJECTED);
                System.out.println("  Declaration " + d.getDeclarationId() + " is now REJECTED.");
            } else {
                System.out.println("  Cancelled. Nothing was changed.");
            }
        }
    }

    // ============================================================ 8. confirm / cancel assessment
    static void confirmAssessment() throws ValidationException {
        title("CONFIRM ASSESSMENT");
        String id = Input.line("  Assessment ID: ").trim();
        TaxAssessment a = Store.assessment(id);
        if (a == null) {
            throw new RecordNotFoundException("No assessment exists with ID '" + id + "'.");
        }
        a.printDetails();
        Rules.show("Penalties on obligation", Rules.m(Finance.penalties(a.getDeclaration().getObligation())));
        Rules.show("Confirmed payments", Rules.m(Finance.paid(a)));
        Rules.show("Outstanding balance", Rules.m(Finance.outstanding(a)));
        int c = Input.choice("  [1] CONFIRM   [2] CANCEL the assessment   [0] Back : ", 0, 2);
        if (c == 0) {
            return;
        }
        String target = c == 1 ? TaxAssessment.CONFIRMED : TaxAssessment.CANCELLED;
        String cur = a.getStatus();
        boolean legal = (TaxAssessment.DRAFT.equals(cur) && !cur.equals(target))
                || (TaxAssessment.CONFIRMED.equals(cur) && TaxAssessment.CANCELLED.equals(target));
        if (!legal) {
            throw new InvalidStatusTransitionException("Invalid status transition: " + cur + " -> " + target
                    + " (allowed: DRAFT->CONFIRMED, DRAFT->CANCELLED, CONFIRMED->CANCELLED).");
        }
        if (TaxAssessment.CANCELLED.equals(target) && (Finance.hasPayments(a) || Finance.hasRefunds(a))) {
            throw new InvalidStatusTransitionException("Assessment " + a.getAssessmentId()
                    + " already has payments or refunds and cannot be cancelled.");
        }
        if (!Input.yes("  Change assessment " + a.getAssessmentId() + " from " + cur + " to " + target + "?")) {
            System.out.println("  Cancelled. Nothing was changed.");
            return;
        }
        a.setStatus(target);
        if (TaxAssessment.CANCELLED.equals(target)) {
            TaxDeclaration d = a.getDeclaration();
            d.setStatus(d.isLate() ? TaxDeclaration.LATE : TaxDeclaration.FILED); // declaration can be assessed again
        }
        System.out.println("  Assessment " + a.getAssessmentId() + " is now " + target + ".");
    }

    // ============================================================ 14. refund request / approval
    static void refundMenu() throws ValidationException {
        int c = Input.choice("  [1] Request a refund   [2] Approve / reject a pending refund   [0] Back : ", 0, 2);
        if (c == 1) {
            Forms.refund();
        } else if (c == 2) {
            String id = Input.line("  Refund ID: ").trim();
            TaxRefund r = Store.refund(id);
            if (r == null) {
                throw new RecordNotFoundException("No refund exists with ID '" + id + "'.");
            }
            r.printDetails();
            if (!TaxRefund.PENDING.equals(r.getStatus())) {
                throw new InvalidStatusTransitionException("Refund " + r.getRefundId() + " is already " + r.getStatus()
                        + "; only PENDING refunds can be decided.");
            }
            RevenueOfficer o = askOfficer();
            int d = Input.choice("  [1] APPROVE   [2] REJECT   [0] Back : ", 0, 2);
            if (d == 0) {
                return;
            }
            if (!o.isActive()) {
                throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is inactive and cannot decide refunds.");
            }
            if (d == 1) {
                if (!o.canApprove(r.getRequestedAmount())) {
                    throw new UnauthorizedApprovalException("Refund " + Rules.m(r.getRequestedAmount())
                            + " exceeds officer " + o.getStaffNumber() + "'s approval limit " + Rules.m(o.getApprovalLimit()) + ".");
                }
                TaxAssessment a = r.getAssessment();
                if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                    throw new PrerequisiteMissingException("The supporting assessment " + a.getAssessmentId() + " is not CONFIRMED.");
                }
                BigDecimal avail = Finance.availableOverpayment(a);
                if (avail.signum() <= 0) {
                    throw new OverpaymentException("There is no verified overpayment left on assessment " + a.getAssessmentId() + ".");
                }
                if (r.getRequestedAmount().compareTo(avail) > 0) {
                    throw new OverpaymentException("The requested " + Rules.m(r.getRequestedAmount())
                            + " now exceeds the verified overpayment " + Rules.m(avail) + ".");
                }
            }
            String target = d == 1 ? TaxRefund.APPROVED : TaxRefund.REJECTED;
            if (!Input.yes("  Set refund " + r.getRefundId() + " to " + target + " (officer " + o.getStaffNumber() + ")?")) {
                System.out.println("  Cancelled. Nothing was changed.");
                return;
            }
            r.decide(target, o, Rules.today());
            System.out.println("  Refund " + r.getRefundId() + " is now " + target + ".");
        }
    }

    // ============================================================ 15. clearance request / issue
    static void clearanceMenu() throws ValidationException {
        int c = Input.choice("  [1] Request a clearance   [2] Issue / reject a pending clearance   [0] Back : ", 0, 2);
        if (c == 1) {
            Forms.clearance();
        } else if (c == 2) {
            String id = Input.line("  Clearance ID: ").trim();
            TaxClearance cl = Store.clearance(id);
            if (cl == null) {
                throw new RecordNotFoundException("No clearance exists with ID '" + id + "'.");
            }
            cl.printDetails();
            if (!TaxClearance.PENDING.equals(cl.getStatus())) {
                throw new InvalidStatusTransitionException("Clearance " + cl.getClearanceId() + " is already " + cl.getStatus()
                        + "; only PENDING requests can be decided.");
            }
            RevenueOfficer o = askOfficer();
            int d = Input.choice("  [1] APPROVE (issue)   [2] REJECT   [0] Back : ", 0, 2);
            if (d == 0) {
                return;
            }
            if (!o.isActive()) {
                throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is inactive and cannot decide clearances.");
            }
            if (d == 1) {
                String blockers = Finance.clearanceBlockers(cl.getTaxpayer());
                if (!blockers.isEmpty()) {
                    throw new PrerequisiteMissingException("Clearance cannot be APPROVED yet:\n" + blockers.trim());
                }
                if (!cl.getExpiryDate().isAfter(Rules.today())) {
                    throw new ValidationException("Expiry date " + cl.getExpiryDate() + " is not after today; it would be expired already.");
                }
            }
            String target = d == 1 ? TaxClearance.APPROVED : TaxClearance.REJECTED;
            if (!Input.yes("  Set clearance " + cl.getClearanceId() + " to " + target + " (officer " + o.getStaffNumber() + ")?")) {
                System.out.println("  Cancelled. Nothing was changed.");
                return;
            }
            cl.decide(target, o);
            System.out.println("  Clearance " + cl.getClearanceId() + " is now " + target + ", approved by " + o.getStaffNumber() + ".");
        }
    }

    // ============================================================ 16. search
    static void search() throws ValidationException {
        title("SEARCH RECORD");
        String key = Input.line("  ID / TIN / national ID / company no. / staff no. / tax code / payment ref: ").trim();
        if (key.isEmpty()) {
            throw new ValidationException("Please type something to search for.");
        }
        Identifiable[] all = Store.all();
        int found = 0;
        for (int i = 0; i < all.length; i++) {
            if (Store.matches(all[i], key)) {
                found++;
                System.out.println();
                ((Validatable) all[i]).printDetails();
            }
        }
        if (found == 0) {
            throw new RecordNotFoundException("No record matches '" + key + "'.");
        }
        System.out.println();
        System.out.println("  " + found + " record(s) found.");
    }

    // ============================================================ 17. update eligible record
    static void update() throws ValidationException {
        title("UPDATE ELIGIBLE RECORD");
        System.out.println("  1 Individual taxpayer   2 Corporate taxpayer   3 Revenue officer   4 Tax type");
        System.out.println("  5 Tax obligation        6 Tax declaration      7 Tax assessment    0 Back");
        System.out.println("  (Payments, penalties, refunds and clearances are ledger records: they change only through their workflows.)");
        int c = Input.choice("  Record kind: ", 0, 7);
        if (c == 0) {
            return;
        }
        String key = Input.line("  Record ID (or TIN for taxpayers): ").trim();
        boolean saved = false;
        switch (c) {
            case 1: {
                RegisteredTaxpayer t = Store.taxpayerByKey(key);
                if (!(t instanceof IndividualTaxpayer)) throw new RecordNotFoundException("No individual taxpayer matches '" + key + "'.");
                t.printDetails();
                saved = Forms.individual((IndividualTaxpayer) t) != null;
                break;
            }
            case 2: {
                RegisteredTaxpayer t = Store.taxpayerByKey(key);
                if (!(t instanceof CorporateTaxpayer)) throw new RecordNotFoundException("No corporate taxpayer matches '" + key + "'.");
                t.printDetails();
                saved = Forms.corporate((CorporateTaxpayer) t) != null;
                break;
            }
            case 3: {
                RevenueOfficer o = (RevenueOfficer) Store.findId(Store.off, Store.nOff, key);
                if (o == null) o = Store.officerByStaff(key);
                if (o == null) throw new RecordNotFoundException("No revenue officer matches '" + key + "'.");
                o.printDetails();
                saved = Forms.officer(o) != null;
                break;
            }
            case 4: {
                TaxType t = Store.typeByKey(key);
                if (t == null) throw new RecordNotFoundException("No tax type matches '" + key + "'.");
                t.printDetails();
                saved = Forms.taxType(t) != null;
                break;
            }
            case 5: {
                TaxObligation o = Store.obligation(key);
                if (o == null) throw new RecordNotFoundException("No obligation matches '" + key + "'.");
                if (Finance.activeDeclaration(o) != null) {
                    throw new InvalidStatusTransitionException("Obligation " + key + " already has a declaration and is no longer eligible for update.");
                }
                o.printDetails();
                saved = Forms.obligation(o) != null;
                break;
            }
            case 6: {
                TaxDeclaration d = Store.declaration(key);
                if (d == null) throw new RecordNotFoundException("No declaration matches '" + key + "'.");
                if (!(TaxDeclaration.FILED.equals(d.getStatus()) || TaxDeclaration.LATE.equals(d.getStatus()))) {
                    throw new InvalidStatusTransitionException("Declaration " + key + " is " + d.getStatus()
                            + "; only FILED or LATE declarations can be updated.");
                }
                d.printDetails();
                saved = Forms.declaration(d) != null;
                break;
            }
            default: {
                TaxAssessment a = Store.assessment(key);
                if (a == null) throw new RecordNotFoundException("No assessment matches '" + key + "'.");
                if (TaxAssessment.CANCELLED.equals(a.getStatus())) {
                    throw new InvalidStatusTransitionException("Assessment " + key + " is CANCELLED and cannot be updated.");
                }
                a.printDetails();
                saved = Forms.assessment(a) != null;
                break;
            }
        }
        System.out.println(saved ? "  Record updated." : "  No update was saved.");
    }

    // ============================================================ 18. taxpayer statement
    static void statement() throws ValidationException {
        title("TAXPAYER STATEMENT (illustrative)");
        RegisteredTaxpayer t = askTaxpayer("  Taxpayer TIN or party ID: ");
        t.printDetails();
        BigDecimal totDue = Finance.ZERO;
        BigDecimal totPaid = Finance.ZERO;
        BigDecimal totOut = Finance.ZERO;
        int obligations = 0;
        for (int i = 0; i < Store.nObl; i++) {
            TaxObligation o = Store.obl[i];
            if (o.getTaxpayer() != t) {
                continue;
            }
            obligations++;
            System.out.println();
            System.out.println("  OBLIGATION " + o.getSummary() + (o.isOverdue(Rules.today()) ? "  [OVERDUE]" : ""));
            TaxDeclaration d = Finance.activeDeclaration(o);
            if (d == null) {
                System.out.println("     Declaration : (none filed)");
                continue;
            }
            System.out.println("     Declaration : " + d.getSummary());
            TaxAssessment a = Finance.activeAssessment(d);
            if (a == null) {
                System.out.println("     Assessment  : (not assessed yet)");
                continue;
            }
            System.out.println("     Assessment  : " + a.getSummary());
            System.out.println("     Penalties   : " + Rules.m(Finance.penalties(o)));
            System.out.println("     Paid        : " + Rules.m(Finance.paid(a)));
            System.out.println("     Outstanding : " + Rules.m(Finance.outstanding(a)));
            if (TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                totDue = totDue.add(Finance.due(a));
                totPaid = totPaid.add(Finance.paid(a));
                totOut = totOut.add(Finance.outstanding(a));
            }
            for (int p = 0; p < Store.nPay; p++) {
                if (Store.pay[p].getAssessment() == a) {
                    System.out.println("        payment  : " + Store.pay[p].getSummary());
                }
            }
        }
        if (obligations == 0) {
            System.out.println("  (no obligations for this taxpayer)");
        }
        System.out.println();
        System.out.println("  CONFIRMED assessments: due " + Rules.m(totDue) + " | paid " + Rules.m(totPaid) + " | outstanding " + Rules.m(totOut));
        for (int i = 0; i < Store.nRef; i++) {
            if (Store.ref[i].getTaxpayer() == t) System.out.println("  Refund    : " + Store.ref[i].getSummary());
        }
        for (int i = 0; i < Store.nClr; i++) {
            if (Store.clr[i].getTaxpayer() == t) System.out.println("  Clearance : " + Store.clr[i].getSummary());
        }
    }

    // ============================================================ 19. outstanding balances
    static void outstanding() {
        title("OUTSTANDING BALANCES");
        BigDecimal grand = Finance.ZERO;
        int count = 0;
        for (int i = 0; i < Store.nAsm; i++) {
            TaxAssessment a = Store.asm[i];
            if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                continue;
            }
            BigDecimal out = Finance.outstanding(a);
            if (out.signum() > 0) {
                count++;
                grand = grand.add(out);
                System.out.println("  " + count + ". " + a.getAssessmentId() + " | TIN " + a.getTaxpayer().getTin() + " "
                        + a.getTaxpayer().getDisplayName() + " | total " + Rules.m(a.getTotal()) + " + penalties "
                        + Rules.m(Finance.penalties(a.getDeclaration().getObligation())) + " - paid " + Rules.m(Finance.paid(a))
                        + " = " + Rules.m(out));
            }
        }
        System.out.println(count == 0 ? "  (no outstanding balances)" : "  TOTAL OUTSTANDING: " + Rules.m(grand));
    }

    // ============================================================ 20. reports
    static void reports() {
        title("TAX REPORTS (fictional figures)");
        System.out.println("  Records: individuals " + Store.nInd + ", corporates " + Store.nCorp + ", officers " + Store.nOff
                + ", tax types " + Store.nTypes + ", obligations " + Store.nObl);
        System.out.println("           declarations " + Store.nDecl + ", assessments " + Store.nAsm + ", payments " + Store.nPay
                + ", penalties " + Store.nPen + ", refunds " + Store.nRef + ", clearances " + Store.nClr);
        int active = 0, suspended = 0, dereg = 0;
        for (int i = 0; i < Store.nInd + Store.nCorp; i++) {
            RegisteredTaxpayer t = i < Store.nInd ? Store.ind[i] : Store.corp[i - Store.nInd];
            if (t.isActive()) active++;
            else if (RegisteredTaxpayer.SUSPENDED.equals(t.getTaxpayerStatus())) suspended++;
            else dereg++;
        }
        System.out.println("  Taxpayers by status: ACTIVE " + active + ", SUSPENDED " + suspended + ", DEREGISTERED " + dereg);

        int late = 0, rejected = 0;
        BigDecimal declared = Finance.ZERO;
        for (int i = 0; i < Store.nDecl; i++) {
            if (Store.decl[i].isLate()) late++;
            if (TaxDeclaration.REJECTED.equals(Store.decl[i].getStatus())) rejected++;
            else declared = declared.add(Store.decl[i].getDeclaredTax());
        }
        BigDecimal assessed = Finance.ZERO, outstanding = Finance.ZERO;
        for (int i = 0; i < Store.nAsm; i++) {
            if (Store.asm[i].isActive()) assessed = assessed.add(Store.asm[i].getTotal());
            if (TaxAssessment.CONFIRMED.equals(Store.asm[i].getStatus())) outstanding = outstanding.add(Finance.outstanding(Store.asm[i]));
        }
        BigDecimal paid = Finance.ZERO, penalties = Finance.ZERO, refunded = Finance.ZERO;
        for (int i = 0; i < Store.nPay; i++) paid = paid.add(Store.pay[i].getAmount());
        for (int i = 0; i < Store.nPen; i++) penalties = penalties.add(Store.pen[i].getPenaltyAmount());
        int pendingRef = 0;
        for (int i = 0; i < Store.nRef; i++) {
            if (TaxRefund.APPROVED.equals(Store.ref[i].getStatus())) refunded = refunded.add(Store.ref[i].getRequestedAmount());
            if (TaxRefund.PENDING.equals(Store.ref[i].getStatus())) pendingRef++;
        }
        int issued = 0;
        for (int i = 0; i < Store.nClr; i++) if (TaxClearance.APPROVED.equals(Store.clr[i].getStatus())) issued++;

        System.out.println();
        System.out.println("  Declarations: " + Store.nDecl + " (late " + late + ", rejected " + rejected + ")");
        System.out.println("  Declared tax (not rejected) : " + Rules.m(declared));
        System.out.println("  Assessed total (not cancel.) : " + Rules.m(assessed));
        System.out.println("  Penalties recorded           : " + Rules.m(penalties));
        System.out.println("  Payments received            : " + Rules.m(paid));
        System.out.println("  Refunds approved             : " + Rules.m(refunded) + " (pending requests: " + pendingRef + ")");
        System.out.println("  Outstanding (confirmed)      : " + Rules.m(outstanding));
        System.out.println("  Clearances issued            : " + issued);

        System.out.println();
        System.out.println("  Per tax type:");
        if (Store.nTypes == 0) {
            System.out.println("    (no tax types)");
        }
        for (int i = 0; i < Store.nTypes; i++) {
            TaxType tt = Store.types[i];
            int obs = 0;
            BigDecimal dec = Finance.ZERO, pd = Finance.ZERO;
            for (int j = 0; j < Store.nObl; j++) {
                if (Store.obl[j].getTaxType() == tt) obs++;
            }
            for (int j = 0; j < Store.nDecl; j++) {
                if (Store.decl[j].getObligation().getTaxType() == tt && Store.decl[j].isActive()) dec = dec.add(Store.decl[j].getDeclaredTax());
            }
            for (int j = 0; j < Store.nPay; j++) {
                if (Store.pay[j].getAssessment().getDeclaration().getObligation().getTaxType() == tt) pd = pd.add(Store.pay[j].getAmount());
            }
            System.out.println("    " + tt.getTaxCode() + " (" + tt.getRate().toPlainString() + "%): obligations " + obs
                    + ", declared " + Rules.m(dec) + ", paid " + Rules.m(pd));
        }
    }

    // ============================================================ 21. polymorphism demonstration
    static void polymorphism() {
        title("RUNTIME POLYMORPHISM DEMONSTRATION");
        int cnt = Store.nInd + Store.nCorp + Store.nOff;
        TaxParty[] parties;
        Identifiable[] ids;
        if (cnt > 0) {
            parties = new TaxParty[cnt];
            int p = 0;
            for (int i = 0; i < Store.nInd; i++) parties[p++] = Store.ind[i];
            for (int i = 0; i < Store.nCorp; i++) parties[p++] = Store.corp[i];
            for (int i = 0; i < Store.nOff; i++) parties[p++] = Store.off[i];
            ids = Store.all();
            System.out.println("  Using the " + cnt + " stored party record(s) and " + ids.length + " stored record(s) in total.");
        } else {
            System.out.println("  No parties are stored yet - using in-memory SAMPLE objects (not saved).");
            LocalDate dob = LocalDate.of(1990, 5, 17);
            parties = new TaxParty[]{
                    new IndividualTaxpayer("DEMO-IND", "Jane", "Doe", "jane.doe@example.com", "0788000001", dob,
                            "100000001", LocalDate.of(2020, 1, 15), "ACTIVE", "Gasabo", "Kimironko", "Kigali",
                            "1199080012345678", "Teacher"),
                    new CorporateTaxpayer("DEMO-COR", "Alice", "Mutoni", "info@acme.example", "0788000002", dob,
                            "100000002", LocalDate.of(2020, 2, 1), "ACTIVE", "Nyarugenge", "Nyarugenge", "Kigali",
                            "ACME-0001", "Acme Trading Ltd", LocalDate.of(2015, 3, 3), "Retail", "Alice Mutoni",
                            new BigDecimal("5000000.00")),
                    new RevenueOfficer("DEMO-OFF", "Bob", "Kamali", "bob.kamali@example.com", "0788000003", dob,
                            "STF001", "Audit", "Senior Officer", LocalDate.of(2018, 6, 1), new BigDecimal("1000000.00"))};
            ids = new Identifiable[parties.length + 1];
            System.arraycopy(parties, 0, ids, 0, parties.length);
            ids[parties.length] = new TaxType("DEMO-TT", "VAT-DEMO", "Demo VAT", new BigDecimal("18.00"), "MONTHLY");
        }

        System.out.println();
        System.out.println("  --- TaxParty[] : same calls, different behaviour at runtime ---");
        for (int i = 0; i < parties.length; i++) {
            TaxParty p = parties[i];
            System.out.println("  [" + i + "] runtime class : " + p.getClass().getSimpleName() + "  (declared type TaxParty)");
            System.out.println("      getDisplayName() : " + p.getDisplayName());
            System.out.println("      getRoleDescription(): " + p.getRoleDescription());
            System.out.println("      isActive()       : " + p.isActive());
            System.out.println("      getSummary()     : " + p.getSummary());
            if (p instanceof RegisteredTaxpayer) {
                RegisteredTaxpayer r = (RegisteredTaxpayer) p;
                System.out.println("      category/identifier/turnover: " + r.getTaxpayerCategory() + " / "
                        + r.getLegalIdentifier() + " / " + Rules.m(r.getTurnover()));
            } else if (p instanceof RevenueOfficer) {
                System.out.println("      canApprove(1,000,000.00)?    : " + ((RevenueOfficer) p).canApprove(new BigDecimal("1000000.00")));
            }
            try {
                p.validate();
                System.out.println("      validate()       : OK");
            } catch (ValidationException e) {
                System.out.println("      validate()       : FAILED - " + e.getMessage());
            }
        }

        System.out.println();
        System.out.println("  --- Identifiable[] : parties and non-party records together ---");
        for (int i = 0; i < ids.length; i++) {
            System.out.println("  [" + i + "] " + String.format("%-20s", ids[i].getClass().getSimpleName()) + " id=" + ids[i].getId()
                    + " | " + ids[i].getDisplayName() + " | active=" + ids[i].isActive());
        }
    }
}
