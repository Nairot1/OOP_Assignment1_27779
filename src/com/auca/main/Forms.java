package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.OverpaymentException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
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

/**
 * One four-step smart form per concrete entity. Each method returns the key of the
 * saved record (TIN, staff number or id) or null when the form was cancelled.
 * Passing an existing record switches the form to UPDATE mode (ids are locked).
 */
final class Forms {
    private static final String[] STEPS_ID = {"IDENTIFICATION / PREREQUISITES", "ENTITY DETAILS",
            "VALIDATION / CALCULATIONS", "REVIEW / SAVE"};

    private Forms() {
    }

    // ============================================================ small helpers
    private static Form.Check txt(String l, int min, int max) { return v -> Rules.text(l, v, min, max); }
    private static Form.Check dateC(String l) { return v -> Rules.date(l, v).toString(); }
    private static Form.Check pastC(String l) { return v -> Rules.pastDate(l, v).toString(); }
    private static Form.Check moneyC(String l, boolean neg, boolean zero) { return v -> Rules.money(l, v, neg, zero).toPlainString(); }
    private static Form.Check choiceC(String l, String... c) { return v -> Rules.oneOf(l, v, c); }
    private static Form.Check yesNoC(String l) { return v -> Rules.yesNo(l, v) ? "YES" : "NO"; }

    private static LocalDate D(Form f, int i) { return LocalDate.parse(f.get(i)); }
    private static LocalDate Dopt(Form f, int i) { return f.get(i).isEmpty() ? null : LocalDate.parse(f.get(i)); }
    private static BigDecimal M(Form f, int i) { return new BigDecimal(f.get(i)); }
    private static boolean YN(Form f, int i) { return f.get(i).equals("YES"); }

    private static boolean full(Class<?> kind) {
        String p = Store.capacityProblem(kind);
        if (p != null) {
            System.out.println("  ! Storage is full for " + p + ". Nothing can be added; existing data is unchanged.");
            return true;
        }
        return false;
    }

    // ---- reference checks (objects are always resolved, never trusted as free text)
    private static Form.Check tpRef(boolean mustBeActive) {
        return v -> {
            String s = Rules.digits("TIN", v, 9);
            RegisteredTaxpayer t = Store.taxpayerByTin(s);
            if (t == null) {
                throw new RecordNotFoundException("No taxpayer is registered with TIN " + s + ".");
            }
            if (mustBeActive && !t.isActive()) {
                throw new ValidationException("Taxpayer " + s + " is " + t.getTaxpayerStatus() + " - it must be ACTIVE.");
            }
            return s;
        };
    }

    private static Form.Check typeRef() {
        return v -> {
            String s = Rules.text("Tax type", v, 2, 30);
            TaxType t = Store.typeByKey(s);
            if (t == null) {
                throw new RecordNotFoundException("No tax type exists with ID or code '" + s + "'.");
            }
            if (!t.isActive()) {
                throw new ValidationException("Tax type " + t.getTaxCode() + " is INACTIVE.");
            }
            return t.getTaxTypeId();
        };
    }

    private static Form.Check oblRef() {
        return v -> {
            String s = Rules.id("Obligation ID", v, 3, 30);
            TaxObligation o = Store.obligation(s);
            if (o == null) {
                throw new RecordNotFoundException("No obligation exists with ID " + s + ".");
            }
            if (!o.isActive()) {
                throw new ValidationException("Obligation " + s + " belongs to an inactive taxpayer or tax type.");
            }
            return o.getObligationId();
        };
    }

    private static Form.Check declRef() {
        return v -> {
            String s = Rules.id("Declaration ID", v, 3, 30);
            TaxDeclaration d = Store.declaration(s);
            if (d == null) {
                throw new RecordNotFoundException("No declaration exists with ID " + s + ".");
            }
            return d.getDeclarationId();
        };
    }

    private static Form.Check asmRef(boolean confirmedOnly) {
        return v -> {
            String s = Rules.id("Assessment ID", v, 3, 30);
            TaxAssessment a = Store.assessment(s);
            if (a == null) {
                throw new RecordNotFoundException("No assessment exists with ID " + s + ".");
            }
            if (confirmedOnly && !TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                throw new InvalidStatusTransitionException("Assessment " + s + " is " + a.getStatus()
                        + "; this operation requires a CONFIRMED assessment.");
            }
            return a.getAssessmentId();
        };
    }

    /** Called by Form when the user chooses "Register prerequisite now". */
    static String register(int kind) {
        System.out.println("  >>> Registering the missing prerequisite (your current form is kept) <<<");
        switch (kind) {
            case 1:
                int c = Input.choice("  [1] Individual taxpayer  [2] Corporate taxpayer  [0] Cancel : ", 0, 2);
                if (c == 1) return individual(null);
                if (c == 2) return corporate(null);
                return null;
            case 2: return officer(null);
            case 3: return taxType(null);
            case 4: return obligation(null);
            case 5: return declaration(null);
            case 6: return assessment(null);
            default: return null;
        }
    }

    // ============================================================ shared party fields (1-12)
    private static void partyFields(Form f, Object self) {
        f.add("Party ID", "String, unique, 4-30", 1, v -> {
            String s = Rules.id("Party ID", v, 4, 30);
            if (Store.partyIdTaken(s, self)) {
                throw new DuplicateRecordException("Party ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("First name", "String, 2-60", 1, txt("First name", 2, 60));
        f.add("Last name", "String, 2-60", 1, txt("Last name", 2, 60));
        f.add("Email", "String, valid email, <=120", 1, Rules::email);
        f.add("Phone", "String, 10-15 digits, optional +", 1, Rules::phone);
        f.add("Date of birth", "LocalDate YYYY-MM-DD, past", 1, pastC("Date of birth"));
    }

    private static void registeredFields(Form f, Object self) {
        f.add("TIN", "String, exactly 9 digits, unique", 2, v -> {
            String s = Rules.digits("TIN", v, 9);
            if (Store.tinTaken(s, self)) {
                throw new DuplicateRecordException("TIN " + s + " is already registered to another taxpayer.");
            }
            return s;
        });
        f.add("Registration date", "LocalDate YYYY-MM-DD, not future", 2, v -> {
            LocalDate r = Rules.pastDate("Registration date", v);
            if (!f.get(6).isEmpty() && !LocalDate.parse(f.get(6)).isBefore(r)) {
                throw new ValidationException("Registration date must be after the date of birth (" + f.get(6) + ").");
            }
            return r.toString();
        });
        f.add("Taxpayer status", "String ACTIVE/SUSPENDED/DEREGISTERED", 2,
                choiceC("Taxpayer status", "ACTIVE", "SUSPENDED", "DEREGISTERED"));
        f.add("District", "String, 2-60", 2, txt("District", 2, 60));
        f.add("Sector", "String, 2-60", 2, txt("Sector", 2, 60));
        f.add("Tax office", "String, 2-60", 2, txt("Tax office", 2, 60));
    }

    private static void presetParty(Form f, TaxParty p) {
        f.preset(1, p.getPartyId());
        f.preset(2, p.getFirstName());
        f.preset(3, p.getLastName());
        f.preset(4, p.getEmail());
        f.preset(5, p.getPhoneNumber());
        f.preset(6, p.getDateOfBirth().toString());
    }

    private static void presetRegistered(Form f, RegisteredTaxpayer r) {
        presetParty(f, r);
        f.preset(7, r.getTin());
        f.preset(8, r.getRegistrationDate().toString());
        f.preset(9, r.getTaxpayerStatus());
        f.preset(10, r.getDistrict());
        f.preset(11, r.getSector());
        f.preset(12, r.getTaxOffice());
    }

    private static void crossPartyDates(Form fm) throws ValidationException {
        if (!D(fm, 6).isBefore(D(fm, 8))) {
            throw new ValidationException("Date of birth must precede the registration date.", 6);
        }
    }

    // ============================================================ 1. Individual taxpayer (18 fields)
    static String individual(IndividualTaxpayer self) {
        boolean upd = self != null;
        if (!upd && full(IndividualTaxpayer.class)) return null;
        Form f = new Form(upd ? "UPDATE INDIVIDUAL TAXPAYER" : "REGISTER INDIVIDUAL TAXPAYER",
                new String[]{"PERSONAL DETAILS", "TAXPAYER REGISTRATION", "INDIVIDUAL AND BUSINESS DETAILS", "REVIEW / SAVE"});
        partyFields(f, self);
        registeredFields(f, self);
        f.add("National ID", "String, exactly 16 digits, unique", 3, v -> {
            String s = Rules.digits("National ID", v, 16);
            if (Store.nationalIdTaken(s, self)) {
                throw new DuplicateRecordException("National ID " + s + " is already registered.");
            }
            return s;
        });
        f.add("Occupation", "String, 2-60", 3, txt("Occupation", 2, 60));
        f.add("Business name", "String, 2-120, optional", 3, txt("Business name", 2, 120)).optional();
        f.add("Business start date", "LocalDate YYYY-MM-DD, optional", 3, pastC("Business start date")).optional();
        f.add("Annual turnover", "BigDecimal >=0, 2 dp, max 999999999999.99", 3, moneyC("Annual turnover", false, true));
        f.add("Resident", "boolean YES/NO", 3, yesNoC("Resident"));
        if (upd) {
            presetRegistered(f, self);
            f.preset(13, self.getNationalId());
            f.preset(14, self.getOccupation());
            f.preset(15, self.getBusinessName());
            f.preset(16, self.getBusinessStartDate() == null ? "" : self.getBusinessStartDate().toString());
            f.preset(17, Rules.m(self.getAnnualTurnover()));
            f.preset(18, self.isResident() ? "YES" : "NO");
            f.lock(1, 7, 13);
        }
        boolean ok = f.run(fm -> {
            crossPartyDates(fm);
            if (Dopt(fm, 16) != null && !Dopt(fm, 16).isBefore(D(fm, 8))) {
                throw new ValidationException("Business start date must precede the registration date.", 16);
            }
            if (!fm.get(15).isEmpty() && fm.get(16).isEmpty()) {
                throw new ValidationException("Business start date is required when a business name is given.", 16);
            }
            if (fm.get(15).isEmpty() && !fm.get(16).isEmpty()) {
                throw new ValidationException("Business name is required when a business start date is given.", 15);
            }
            IndividualTaxpayer c = new IndividualTaxpayer(fm.get(1), fm.get(2), fm.get(3), fm.get(4), fm.get(5), D(fm, 6),
                    fm.get(7), D(fm, 8), fm.get(9), fm.get(10), fm.get(11), fm.get(12),
                    fm.get(13), fm.get(14), fm.get(15), Dopt(fm, 16), M(fm, 17), YN(fm, 18));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(7) : null;
    }

    // ============================================================ 2. Corporate taxpayer (18 fields)
    static String corporate(CorporateTaxpayer self) {
        boolean upd = self != null;
        if (!upd && full(CorporateTaxpayer.class)) return null;
        Form f = new Form(upd ? "UPDATE CORPORATE TAXPAYER" : "REGISTER CORPORATE TAXPAYER",
                new String[]{"CONTACT PERSON DETAILS", "TAXPAYER REGISTRATION", "COMPANY DETAILS", "REVIEW / SAVE"});
        partyFields(f, self);
        registeredFields(f, self);
        f.add("Company reg. no.", "String, 5-30 UPPERCASE/digits/-, unique", 3, v -> {
            String s = Rules.companyNo(v);
            if (Store.companyNoTaken(s, self)) {
                throw new DuplicateRecordException("Company registration number " + s + " is already registered.");
            }
            return s;
        });
        f.add("Legal name", "String, 3-120", 3, txt("Legal name", 3, 120));
        f.add("Incorporation date", "LocalDate YYYY-MM-DD, past", 3, pastC("Incorporation date"));
        f.add("Business sector", "String, 2-60", 3, txt("Business sector", 2, 60));
        f.add("Authorized rep.", "String, 2-60", 3, txt("Authorized representative", 2, 60));
        f.add("Annual turnover", "BigDecimal >=0, 2 dp, max 999999999999.99", 3, moneyC("Annual turnover", false, true));
        if (upd) {
            presetRegistered(f, self);
            f.preset(13, self.getCompanyRegistrationNo());
            f.preset(14, self.getLegalName());
            f.preset(15, self.getIncorporationDate().toString());
            f.preset(16, self.getBusinessSector());
            f.preset(17, self.getAuthorizedRepresentative());
            f.preset(18, Rules.m(self.getAnnualTurnover()));
            f.lock(1, 7, 13);
        }
        boolean ok = f.run(fm -> {
            crossPartyDates(fm);
            if (!D(fm, 15).isBefore(D(fm, 8))) {
                throw new ValidationException("Incorporation date must precede the registration date.", 15);
            }
            CorporateTaxpayer c = new CorporateTaxpayer(fm.get(1), fm.get(2), fm.get(3), fm.get(4), fm.get(5), D(fm, 6),
                    fm.get(7), D(fm, 8), fm.get(9), fm.get(10), fm.get(11), fm.get(12),
                    fm.get(13), fm.get(14), D(fm, 15), fm.get(16), fm.get(17), M(fm, 18));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(7) : null;
    }

    // ============================================================ 3. Revenue officer (12 fields)
    static String officer(RevenueOfficer self) {
        boolean upd = self != null;
        if (!upd && full(RevenueOfficer.class)) return null;
        Form f = new Form(upd ? "UPDATE REVENUE OFFICER" : "REGISTER REVENUE OFFICER",
                new String[]{"PERSONAL DETAILS", "OFFICER DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        partyFields(f, self);
        f.add("Staff number", "String, 3-20, unique", 2, v -> {
            String s = Rules.id("Staff number", v, 3, 20);
            if (Store.staffTaken(s, self)) {
                throw new DuplicateRecordException("Staff number " + s + " already exists.");
            }
            return s;
        });
        f.add("Department", "String, 2-60", 2, txt("Department", 2, 60));
        f.add("Role", "String, 2-60", 2, txt("Role", 2, 60));
        f.add("Hire date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Hire date"));
        f.add("Approval limit", "BigDecimal >=0, 2 dp", 2, moneyC("Approval limit", false, true));
        f.add("Active", "boolean YES/NO", 2, yesNoC("Active"));
        f.hook(fm -> {
            if (!D(fm, 10).isAfter(D(fm, 6))) {
                throw new ValidationException("Hire date must be after the date of birth.", 10);
            }
            fm.say("Officer " + fm.get(2) + " " + fm.get(3) + " may approve amounts up to " + fm.get(11)
                    + " (" + (YN(fm, 12) ? "active" : "inactive - cannot approve anything") + ").");
        });
        if (upd) {
            presetParty(f, self);
            f.preset(7, self.getStaffNumber());
            f.preset(8, self.getDepartment());
            f.preset(9, self.getRole());
            f.preset(10, self.getHireDate().toString());
            f.preset(11, Rules.m(self.getApprovalLimit()));
            f.preset(12, self.isActive() ? "YES" : "NO");
            f.lock(1, 7);
        }
        boolean ok = f.run(fm -> {
            RevenueOfficer c = new RevenueOfficer(fm.get(1), fm.get(2), fm.get(3), fm.get(4), fm.get(5), D(fm, 6),
                    fm.get(7), fm.get(8), fm.get(9), D(fm, 10), M(fm, 11), YN(fm, 12));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(7) : null;
    }

    // ============================================================ 4. Tax type
    static String taxType(TaxType self) {
        boolean upd = self != null;
        if (!upd && full(TaxType.class)) return null;
        Form f = new Form(upd ? "UPDATE TAX TYPE" : "REGISTER TAX TYPE",
                new String[]{"IDENTIFICATION", "TAX DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Tax type ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Tax type ID", v, 3, 30);
            if (Store.typeIdTaken(s, self)) {
                throw new DuplicateRecordException("Tax type ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Tax code", "String, unique, 2-20 UPPERCASE/digits/-", 1, v -> {
            String s = v == null ? "" : v.trim();
            if (!s.matches("[A-Z0-9-]{2,20}")) {
                throw new ValidationException("Tax code must be 2-20 UPPERCASE letters, digits or hyphens.");
            }
            if (Store.typeCodeTaken(s, self)) {
                throw new DuplicateRecordException("Tax code '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Tax name", "String, 3-60", 2, txt("Tax name", 3, 60));
        f.add("Rate (%)", "BigDecimal 0-100 inclusive, 2 dp", 2, v -> Rules.rate("Tax rate", v).toPlainString());
        f.add("Filing frequency", "String MONTHLY/QUARTERLY/ANNUAL", 2, choiceC("Filing frequency", "MONTHLY", "QUARTERLY", "ANNUAL"));
        f.add("Active", "boolean YES/NO", 2, yesNoC("Active"));
        f.hook(fm -> {
            BigDecimal rate = new BigDecimal(fm.get(4));
            if (upd && rate.compareTo(self.getRate()) != 0) {
                for (int i = 0; i < Store.nObl; i++) {
                    if (Store.obl[i].getTaxType() == self && Finance.activeDeclaration(Store.obl[i]) != null) {
                        throw new ValidationException("The rate cannot change after declarations exist for this tax type.", 4);
                    }
                }
            }
            fm.say("Illustrative check: tax on 1000.00 at " + rate.toPlainString() + "% = "
                    + Rules.m(Rules.pct(new BigDecimal("1000.00"), rate)) + "  (FICTIONAL rate, not official tax law)");
        });
        if (upd) {
            f.preset(1, self.getTaxTypeId());
            f.preset(2, self.getTaxCode());
            f.preset(3, self.getTaxName());
            f.preset(4, self.getRate().toPlainString());
            f.preset(5, self.getFilingFrequency());
            f.preset(6, self.isActive() ? "YES" : "NO");
            f.lock(1, 2);
        }
        boolean ok = f.run(fm -> {
            TaxType c = new TaxType(fm.get(1), fm.get(2), fm.get(3), new BigDecimal(fm.get(4)), fm.get(5), YN(fm, 6));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 5. Tax obligation
    static String obligation(TaxObligation self) {
        boolean upd = self != null;
        if (!upd && full(TaxObligation.class)) return null;
        Form f = new Form(upd ? "UPDATE TAX OBLIGATION" : "CREATE TAX OBLIGATION",
                new String[]{"IDENTIFICATION / PREREQUISITES", "TAX PERIOD", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Obligation ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Obligation ID", v, 3, 30);
            if (Store.obligationIdTaken(s, self)) {
                throw new DuplicateRecordException("Obligation ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Taxpayer TIN", "RegisteredTaxpayer, existing ACTIVE TIN", 1, tpRef(true)).prereq(1);
        f.add("Tax type", "TaxType, existing ACTIVE id/code", 1, typeRef()).prereq(3);
        f.add("Period start", "LocalDate YYYY-MM-DD", 2, dateC("Period start"));
        f.add("Period end", "LocalDate YYYY-MM-DD, >= start", 2, dateC("Period end"));
        f.add("Due date", "LocalDate YYYY-MM-DD, >= period end", 2, dateC("Due date"));
        f.hook(fm -> {
            LocalDate start = D(fm, 4);
            LocalDate end = D(fm, 5);
            LocalDate due = D(fm, 6);
            if (start.isAfter(end)) {
                throw new InvalidTaxPeriodException("Period start " + start + " must be on or before period end " + end + ".", 4);
            }
            if (due.isBefore(end)) {
                throw new InvalidTaxPeriodException("Due date " + due + " must not precede period end " + end + ".", 6);
            }
            RegisteredTaxpayer tp = Store.taxpayerByTin(fm.get(2));
            TaxType tt = Store.typeByKey(fm.get(3));
            for (int i = 0; i < Store.nObl; i++) {
                TaxObligation o = Store.obl[i];
                if (o != self && o.getTaxpayer() == tp && o.getTaxType() == tt && o.overlaps(start, end)) {
                    throw new InvalidTaxPeriodException("Period overlaps obligation " + o.getObligationId() + " ("
                            + o.getPeriodStart() + ".." + o.getPeriodEnd() + ") for the same taxpayer and tax type.", 4);
                }
            }
            fm.say("Taxpayer: " + tp.getDisplayName() + " | Tax type: " + tt.getDisplayName() + " (" + tt.getRate().toPlainString() + "%)");
            fm.say("Period " + start + " .. " + end + ", due " + due + " - no overlap found.");
        });
        if (upd) {
            f.preset(1, self.getObligationId());
            f.preset(2, self.getTaxpayer().getTin());
            f.preset(3, self.getTaxType().getTaxTypeId());
            f.preset(4, self.getPeriodStart().toString());
            f.preset(5, self.getPeriodEnd().toString());
            f.preset(6, self.getDueDate().toString());
            f.lock(1, 2, 3);
        }
        boolean ok = f.run(fm -> {
            TaxObligation c = new TaxObligation(fm.get(1), Store.taxpayerByTin(fm.get(2)), Store.typeByKey(fm.get(3)),
                    D(fm, 4), D(fm, 5), D(fm, 6));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 6. Tax declaration
    static String declaration(TaxDeclaration self) {
        boolean upd = self != null;
        if (!upd && full(TaxDeclaration.class)) return null;
        Form f = new Form(upd ? "UPDATE TAX DECLARATION" : "FILE TAX DECLARATION",
                new String[]{"IDENTIFICATION / PREREQUISITES", "DECLARATION DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Declaration ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Declaration ID", v, 3, 30);
            if (Store.declarationIdTaken(s, self)) {
                throw new DuplicateRecordException("Declaration ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Obligation ID", "TaxObligation, existing id", 1, oblRef()).prereq(4);
        f.add("Filing date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Filing date"));
        f.add("Taxable amount", "BigDecimal >=0, 2 dp", 2, moneyC("Taxable amount", false, true));
        f.add("Declared tax", "BigDecimal >=0, 2 dp", 2, moneyC("Declared tax", false, true));
        f.add("Status", "String FILED/LATE (automatic)", 3, null).computed();
        f.hook(fm -> {
            TaxObligation o = Store.obligation(fm.get(2));
            if (o == null || !o.isActive()) {
                throw new ValidationException("The obligation is missing or its taxpayer/tax type is inactive.", 2);
            }
            for (int i = 0; i < Store.nDecl; i++) {
                TaxDeclaration d = Store.decl[i];
                if (d != self && d.getObligation() == o && d.isActive()) {
                    throw new DuplicateRecordException("Obligation " + o.getObligationId()
                            + " already has an active declaration (" + d.getDeclarationId() + "). Only one is allowed.", 2);
                }
            }
            BigDecimal taxable = M(fm, 4);
            BigDecimal declared = M(fm, 5);
            BigDecimal rate = o.getTaxType().getRate();
            BigDecimal expected = o.getTaxType().calculateTax(taxable);
            fm.say("Expected tax = " + Rules.m(taxable) + " x " + rate.toPlainString() + " / 100 = " + Rules.m(expected)
                    + " (HALF_UP, 2 dp)");
            if (expected.subtract(declared).abs().compareTo(Finance.TOLERANCE) > 0) {
                throw new InvalidTaxCalculationException("Declared tax " + Rules.m(declared) + " does not match the expected "
                        + Rules.m(expected) + " (tolerance 0.01). Correct the declared tax.", 5);
            }
            String st = D(fm, 3).isAfter(o.getDueDate()) ? TaxDeclaration.LATE : TaxDeclaration.FILED;
            fm.setComputed(6, st);
            fm.say("Due date " + o.getDueDate() + ", filing date " + fm.get(3) + " -> status " + st
                    + (st.equals(TaxDeclaration.LATE) ? " (filing date is kept as entered)" : ""));
        });
        if (upd) {
            f.preset(1, self.getDeclarationId());
            f.preset(2, self.getObligation().getObligationId());
            f.preset(3, self.getFilingDate().toString());
            f.preset(4, Rules.m(self.getTaxableAmount()));
            f.preset(5, Rules.m(self.getDeclaredTax()));
            f.lock(1, 2);
        }
        boolean ok = f.run(fm -> {
            TaxDeclaration c = new TaxDeclaration(fm.get(1), Store.obligation(fm.get(2)), D(fm, 3), M(fm, 4), M(fm, 5), fm.get(6));
            c.validate();
            if (upd) Store.replace(self, c); else Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 7. Tax assessment
    static String assessment(TaxAssessment self) {
        boolean upd = self != null;
        if (!upd && full(TaxAssessment.class)) return null;
        Form f = new Form(upd ? "UPDATE TAX ASSESSMENT" : "ASSESS DECLARATION",
                new String[]{"IDENTIFICATION / PREREQUISITES", "ASSESSMENT DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Assessment ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Assessment ID", v, 3, 30);
            if (Store.assessmentIdTaken(s, self)) {
                throw new DuplicateRecordException("Assessment ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Declaration ID", "TaxDeclaration, existing id", 1, declRef()).prereq(5);
        f.add("Assessed tax", "BigDecimal >=0, 2 dp", 2, moneyC("Assessed tax", false, true));
        f.add("Adjustment amount", "BigDecimal, may be negative, 2 dp", 2, moneyC("Adjustment amount", true, true));
        f.add("Assessment date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Assessment date"));
        f.add("Status", "String DRAFT/CONFIRMED/CANCELLED (auto)", 3, null).computed();
        f.hook(fm -> {
            TaxDeclaration d = Store.declaration(fm.get(2));
            if (d == null) {
                throw new RecordNotFoundException("Declaration " + fm.get(2) + " no longer exists.", 2);
            }
            if (TaxDeclaration.REJECTED.equals(d.getStatus())) {
                throw new InvalidStatusTransitionException("Declaration " + d.getDeclarationId() + " was REJECTED and cannot be assessed.", 2);
            }
            if (!upd && !(TaxDeclaration.FILED.equals(d.getStatus()) || TaxDeclaration.LATE.equals(d.getStatus()))) {
                throw new InvalidStatusTransitionException("Declaration " + d.getDeclarationId() + " is " + d.getStatus()
                        + "; only FILED or LATE declarations can be assessed (one assessment per declaration).", 2);
            }
            BigDecimal assessed = M(fm, 3);
            BigDecimal adj = M(fm, 4);
            BigDecimal expected = d.expectedTax();
            fm.say("Declared tax " + Rules.m(d.getDeclaredTax()) + " | expected tax " + Rules.m(expected));
            if (adj.signum() == 0 && expected.subtract(assessed).abs().compareTo(Finance.TOLERANCE) > 0) {
                throw new InvalidTaxCalculationException("Assessed tax " + Rules.m(assessed) + " differs from expected "
                        + Rules.m(expected) + ". Correct it or document an adjustment amount.", 3);
            }
            BigDecimal total = assessed.add(adj);
            fm.say("Total = " + Rules.m(assessed) + " + (" + Rules.m(adj) + ") = " + Rules.m(total));
            if (total.signum() < 0) {
                throw new InvalidTaxCalculationException("Assessment total " + Rules.m(total) + " cannot be negative.", 4);
            }
            if (D(fm, 5).isBefore(d.getFilingDate())) {
                throw new ValidationException("Assessment date cannot precede the filing date " + d.getFilingDate() + ".", 5);
            }
            fm.setComputed(6, upd ? self.getStatus() : TaxAssessment.DRAFT);
        });
        if (upd) {
            f.preset(1, self.getAssessmentId());
            f.preset(2, self.getDeclaration().getDeclarationId());
            f.preset(3, Rules.m(self.getAssessedTax()));
            f.preset(4, Rules.m(self.getAdjustmentAmount()));
            f.preset(5, self.getAssessmentDate().toString());
            f.lock(1, 2);
            if (TaxAssessment.CONFIRMED.equals(self.getStatus())) {
                f.lock(3, 5); // a confirmed assessment may only receive an authorised adjustment
            }
        }
        boolean ok = f.run(fm -> {
            TaxDeclaration d = Store.declaration(fm.get(2));
            TaxAssessment c = new TaxAssessment(fm.get(1), d, M(fm, 3), M(fm, 4), D(fm, 5), fm.get(6));
            c.validate();
            if (upd) {
                Store.replace(self, c);
            } else {
                Store.add(c);
                d.setStatus(TaxDeclaration.ASSESSED);
            }
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 8. Tax payment
    static String payment() {
        if (full(TaxPayment.class)) return null;
        Form f = new Form("RECORD TAX PAYMENT",
                new String[]{"IDENTIFICATION / PREREQUISITES", "PAYMENT DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Payment ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Payment ID", v, 3, 30);
            if (Store.paymentIdTaken(s)) {
                throw new DuplicateRecordException("Payment ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Assessment ID", "TaxAssessment, CONFIRMED, existing id", 1, asmRef(true)).prereq(6);
        f.add("Payment reference", "String, unique globally, 3-40, letters/digits/-/_", 2, v -> {
            String s = Rules.id("Payment reference", v, 3, 40);
            if (Store.paymentRefTaken(s)) {
                throw new DuplicateRecordException("Payment reference '" + s + "' was already used (duplicates are rejected).");
            }
            return s;
        });
        f.add("Amount", "BigDecimal >0, 2 dp, <= outstanding", 2, moneyC("Payment amount", false, false));
        f.add("Payment date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Payment date"));
        f.add("Payment method", "String CASH/BANK_TRANSFER/MOBILE_MONEY/CARD/CHEQUE", 2,
                choiceC("Payment method", "CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD", "CHEQUE"));
        f.hook(fm -> {
            TaxAssessment a = Store.assessment(fm.get(2));
            if (a == null || !TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                throw new InvalidStatusTransitionException("Payments require a CONFIRMED assessment.", 2);
            }
            BigDecimal outstanding = Finance.outstanding(a);
            BigDecimal amount = M(fm, 4);
            fm.say("Assessment total " + Rules.m(a.getTotal()) + " + penalties "
                    + Rules.m(Finance.penalties(a.getDeclaration().getObligation())) + " - paid " + Rules.m(Finance.paid(a))
                    + " = outstanding " + Rules.m(outstanding));
            if (outstanding.signum() <= 0) {
                throw new OverpaymentException("Nothing is outstanding on assessment " + a.getAssessmentId() + ".", 2);
            }
            if (amount.compareTo(outstanding) > 0) {
                throw new OverpaymentException("Amount " + Rules.m(amount) + " exceeds the outstanding balance "
                        + Rules.m(outstanding) + ".", 4);
            }
            fm.say("Balance after this payment: " + Rules.m(outstanding.subtract(amount)));
        });
        boolean ok = f.run(fm -> {
            TaxPayment c = new TaxPayment(fm.get(1), Store.assessment(fm.get(2)), fm.get(3), M(fm, 4), D(fm, 5), fm.get(6));
            c.validate();
            Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 9. Penalty
    static String penalty() {
        if (full(Penalty.class)) return null;
        Form f = new Form("CALCULATE / RECORD PENALTY (illustrative)",
                new String[]{"IDENTIFICATION / PREREQUISITES", "PENALTY TYPE AND RATE", "CALCULATION", "REVIEW / SAVE"});
        f.add("Penalty ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Penalty ID", v, 3, 30);
            if (Store.penaltyIdTaken(s)) {
                throw new DuplicateRecordException("Penalty ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Obligation ID", "TaxObligation, existing id", 1, oblRef()).prereq(4);
        f.add("Penalty type", "String LATE_FILING/LATE_PAYMENT", 2, choiceC("Penalty type", Penalty.LATE_FILING, Penalty.LATE_PAYMENT));
        f.add("Base amount", "BigDecimal >0 (automatic)", 3, null).computed();
        f.add("Penalty rate (%)", "BigDecimal 0-100 (illustrative: 5)", 2, v -> Rules.rate("Penalty rate", v).toPlainString());
        f.add("Penalty amount", "BigDecimal, base x rate / 100 (auto)", 3, null).computed();
        f.hook(fm -> {
            TaxObligation o = Store.obligation(fm.get(2));
            String type = fm.get(3);
            for (int i = 0; i < Store.nPen; i++) {
                if (Store.pen[i].getObligation() == o && Store.pen[i].getPenaltyType().equals(type)) {
                    throw new DuplicateRecordException("A " + type + " penalty already exists for obligation "
                            + o.getObligationId() + " (one per obligation and type).", 3);
                }
            }
            TaxDeclaration d = Finance.activeDeclaration(o);
            if (d == null) {
                throw new PrerequisiteMissingException("Obligation " + o.getObligationId()
                        + " has no active declaration, so there is no penalty base.", 2);
            }
            BigDecimal base;
            if (Penalty.LATE_FILING.equals(type)) {
                if (!d.isLate()) {
                    throw new ValidationException("Declaration " + d.getDeclarationId() + " was filed on time (" + d.getFilingDate()
                            + " <= due " + o.getDueDate() + "); no late-filing penalty applies.", 3);
                }
                base = d.getDeclaredTax();
                fm.say("Late filing: filed " + d.getFilingDate() + " after due date " + o.getDueDate() + "; base = declared tax.");
            } else {
                TaxAssessment a = Finance.activeAssessment(d);
                if (a == null || !TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                    throw new PrerequisiteMissingException("A late-payment penalty needs a CONFIRMED assessment for the obligation.", 2);
                }
                if (!o.isOverdue(Rules.today())) {
                    throw new ValidationException("Obligation is not overdue yet (due " + o.getDueDate() + ").", 3);
                }
                base = Finance.outstanding(a);
                if (base.signum() <= 0) {
                    throw new ValidationException("Nothing is outstanding, so no late-payment penalty applies.", 3);
                }
                fm.say("Late payment: base = outstanding balance of assessment " + a.getAssessmentId() + ".");
            }
            BigDecimal rate = new BigDecimal(fm.get(5));
            BigDecimal amount = Rules.pct(base, rate);
            if (amount.signum() <= 0) {
                throw new InvalidTaxCalculationException("The penalty rounds to zero; use a higher rate.", 5);
            }
            fm.say(Rules.m(base) + " x " + rate.toPlainString() + " / 100 = " + Rules.m(amount) + " (HALF_UP, 2 dp)");
            fm.setComputed(4, base.toPlainString());
            fm.setComputed(6, amount.toPlainString());
        });
        boolean ok = f.run(fm -> {
            Penalty c = new Penalty(fm.get(1), Store.obligation(fm.get(2)), fm.get(3), M(fm, 4), new BigDecimal(fm.get(5)), M(fm, 6));
            c.validate();
            Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 10. Refund request
    static String refund() {
        if (full(TaxRefund.class)) return null;
        Form f = new Form("REQUEST TAX REFUND",
                new String[]{"IDENTIFICATION / PREREQUISITES", "REFUND DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Refund ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Refund ID", v, 3, 30);
            if (Store.refundIdTaken(s)) {
                throw new DuplicateRecordException("Refund ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Taxpayer TIN", "RegisteredTaxpayer, existing TIN", 1, tpRef(false)).prereq(1);
        f.add("Assessment ID", "TaxAssessment, CONFIRMED, existing id", 1, asmRef(true)).prereq(6);
        f.add("Requested amount", "BigDecimal >0, 2 dp, <= overpayment", 2, moneyC("Requested amount", false, false));
        f.add("Request date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Request date"));
        f.add("Status", "String PENDING (automatic)", 3, null).computed();
        f.hook(fm -> {
            RegisteredTaxpayer t = Store.taxpayerByTin(fm.get(2));
            TaxAssessment a = Store.assessment(fm.get(3));
            if (a.getTaxpayer() != t) {
                throw new ValidationException("Assessment " + a.getAssessmentId() + " does not belong to taxpayer " + t.getTin() + ".", 3);
            }
            if (Finance.hasPendingRefund(a)) {
                throw new DuplicateRecordException("A pending refund already exists for assessment " + a.getAssessmentId() + ".", 3);
            }
            BigDecimal avail = Finance.availableOverpayment(a);
            fm.say("Due " + Rules.m(Finance.due(a)) + " | paid " + Rules.m(Finance.paid(a)) + " | already refunded "
                    + Rules.m(Finance.refunded(a)) + " | verified overpayment available " + Rules.m(avail));
            if (avail.signum() <= 0) {
                throw new OverpaymentException("There is no verified overpayment on assessment " + a.getAssessmentId()
                        + ", so a refund cannot be requested.", 3);
            }
            if (M(fm, 4).compareTo(avail) > 0) {
                throw new OverpaymentException("Requested " + Rules.m(M(fm, 4)) + " exceeds the verified overpayment "
                        + Rules.m(avail) + ".", 4);
            }
            fm.setComputed(6, TaxRefund.PENDING);
        });
        boolean ok = f.run(fm -> {
            TaxRefund c = new TaxRefund(fm.get(1), Store.taxpayerByTin(fm.get(2)), Store.assessment(fm.get(3)),
                    M(fm, 4), D(fm, 5), fm.get(6));
            c.validate();
            Store.add(c);
        });
        return ok ? f.get(1) : null;
    }

    // ============================================================ 11. Clearance request
    static String clearance() {
        if (full(TaxClearance.class)) return null;
        Form f = new Form("REQUEST TAX CLEARANCE",
                new String[]{"IDENTIFICATION / PREREQUISITES", "CLEARANCE DETAILS", "VALIDATION / CALCULATIONS", "REVIEW / SAVE"});
        f.add("Clearance ID", "String, unique, 3-30", 1, v -> {
            String s = Rules.id("Clearance ID", v, 3, 30);
            if (Store.clearanceIdTaken(s)) {
                throw new DuplicateRecordException("Clearance ID '" + s + "' already exists.");
            }
            return s;
        });
        f.add("Taxpayer TIN", "RegisteredTaxpayer, existing TIN", 1, tpRef(false)).prereq(1);
        f.add("Request date", "LocalDate YYYY-MM-DD, not future", 2, pastC("Request date"));
        f.add("Expiry date", "LocalDate YYYY-MM-DD, after request", 2, dateC("Expiry date"));
        f.add("Status", "String PENDING (automatic)", 3, null).computed();
        f.add("Approved by", "RevenueOfficer (set when decided)", 3, null).computed();
        f.hook(fm -> {
            if (!D(fm, 4).isAfter(D(fm, 3))) {
                throw new ValidationException("Expiry date must be after the request date.", 4);
            }
            RegisteredTaxpayer t = Store.taxpayerByTin(fm.get(2));
            for (int i = 0; i < Store.nClr; i++) {
                if (Store.clr[i].getTaxpayer() == t && TaxClearance.PENDING.equals(Store.clr[i].getStatus())) {
                    throw new DuplicateRecordException("Taxpayer " + t.getTin() + " already has a pending clearance request ("
                            + Store.clr[i].getClearanceId() + ").", 2);
                }
            }
            String b = Finance.clearanceBlockers(t);
            fm.say(b.isEmpty() ? "Pre-check: the taxpayer is currently eligible." : "Pre-check - NOT eligible yet:");
            if (!b.isEmpty()) {
                fm.say(b.trim());
            }
            fm.setComputed(5, TaxClearance.PENDING);
            fm.setComputed(6, "");
        });
        boolean ok = f.run(fm -> {
            TaxClearance c = new TaxClearance(fm.get(1), Store.taxpayerByTin(fm.get(2)), D(fm, 3), D(fm, 4), fm.get(5), null);
            c.validate();
            Store.add(c);
        });
        return ok ? f.get(1) : null;
    }
}
