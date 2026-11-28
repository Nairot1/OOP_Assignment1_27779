package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.interfaces.Identifiable;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import com.auca.taxtype.TaxType;

/**
 * In-memory storage using ONLY fixed-size typed arrays and integer counters.
 * No List/Map/Set/Stream. Only occupied entries (index < counter) are ever read.
 */
final class Store {
    static final IndividualTaxpayer[] ind = new IndividualTaxpayer[100];
    static int nInd;
    static final CorporateTaxpayer[] corp = new CorporateTaxpayer[100];
    static int nCorp;
    static final RevenueOfficer[] off = new RevenueOfficer[50];
    static int nOff;
    static final TaxType[] types = new TaxType[30];
    static int nTypes;
    static final TaxObligation[] obl = new TaxObligation[300];
    static int nObl;
    static final TaxDeclaration[] decl = new TaxDeclaration[300];
    static int nDecl;
    static final TaxAssessment[] asm = new TaxAssessment[300];
    static int nAsm;
    static final TaxPayment[] pay = new TaxPayment[300];
    static int nPay;
    static final Penalty[] pen = new Penalty[100];
    static int nPen;
    static final TaxRefund[] ref = new TaxRefund[100];
    static int nRef;
    static final TaxClearance[] clr = new TaxClearance[100];
    static int nClr;

    private Store() {
    }

    // ------------------------------------------------------------ generic lookup
    static Identifiable findId(Identifiable[] a, int n, String id) {
        if (id == null) {
            return null;
        }
        for (int i = 0; i < n; i++) {
            if (a[i].getId().equalsIgnoreCase(id.trim())) {
                return a[i];
            }
        }
        return null;
    }

    private static boolean taken(Identifiable[] a, int n, String id, Object self) {
        Identifiable x = findId(a, n, id);
        return x != null && x != self;
    }

    // ------------------------------------------------------------ typed finders
    static RegisteredTaxpayer taxpayerByTin(String tin) {
        for (int i = 0; i < nInd; i++) {
            if (ind[i].getTin().equals(tin)) {
                return ind[i];
            }
        }
        for (int i = 0; i < nCorp; i++) {
            if (corp[i].getTin().equals(tin)) {
                return corp[i];
            }
        }
        return null;
    }

    /** Finds a taxpayer by TIN or by party ID. */
    static RegisteredTaxpayer taxpayerByKey(String key) {
        if (key == null) {
            return null;
        }
        String k = key.trim();
        RegisteredTaxpayer t = taxpayerByTin(k);
        if (t != null) {
            return t;
        }
        t = (RegisteredTaxpayer) findId(ind, nInd, k);
        return t != null ? t : (RegisteredTaxpayer) findId(corp, nCorp, k);
    }

    static RevenueOfficer officerByStaff(String staff) {
        for (int i = 0; i < nOff; i++) {
            if (off[i].getStaffNumber().equalsIgnoreCase(staff.trim())) {
                return off[i];
            }
        }
        return null;
    }

    static TaxType typeByKey(String key) {
        for (int i = 0; i < nTypes; i++) {
            if (types[i].getTaxTypeId().equalsIgnoreCase(key.trim()) || types[i].getTaxCode().equalsIgnoreCase(key.trim())) {
                return types[i];
            }
        }
        return null;
    }

    static TaxObligation obligation(String id) { return (TaxObligation) findId(obl, nObl, id); }
    static TaxDeclaration declaration(String id) { return (TaxDeclaration) findId(decl, nDecl, id); }
    static TaxAssessment assessment(String id) { return (TaxAssessment) findId(asm, nAsm, id); }
    static TaxRefund refund(String id) { return (TaxRefund) findId(ref, nRef, id); }
    static TaxClearance clearance(String id) { return (TaxClearance) findId(clr, nClr, id); }

    // ------------------------------------------------------------ uniqueness checks
    static boolean partyIdTaken(String id, Object self) {
        return taken(ind, nInd, id, self) || taken(corp, nCorp, id, self) || taken(off, nOff, id, self);
    }

    static boolean tinTaken(String tin, Object self) {
        RegisteredTaxpayer t = taxpayerByTin(tin);
        return t != null && t != self;
    }

    static boolean nationalIdTaken(String nid, Object self) {
        for (int i = 0; i < nInd; i++) {
            if (ind[i].getNationalId().equals(nid) && ind[i] != self) {
                return true;
            }
        }
        return false;
    }

    static boolean companyNoTaken(String no, Object self) {
        for (int i = 0; i < nCorp; i++) {
            if (corp[i].getCompanyRegistrationNo().equals(no) && corp[i] != self) {
                return true;
            }
        }
        return false;
    }

    static boolean staffTaken(String staff, Object self) {
        RevenueOfficer o = officerByStaff(staff);
        return o != null && o != self;
    }

    static boolean typeIdTaken(String id, Object self) { return taken(types, nTypes, id, self); }

    static boolean typeCodeTaken(String code, Object self) {
        for (int i = 0; i < nTypes; i++) {
            if (types[i].getTaxCode().equalsIgnoreCase(code) && types[i] != self) {
                return true;
            }
        }
        return false;
    }

    static boolean obligationIdTaken(String id, Object self) { return taken(obl, nObl, id, self); }
    static boolean declarationIdTaken(String id, Object self) { return taken(decl, nDecl, id, self); }
    static boolean assessmentIdTaken(String id, Object self) { return taken(asm, nAsm, id, self); }
    static boolean paymentIdTaken(String id) { return taken(pay, nPay, id, null); }
    static boolean penaltyIdTaken(String id) { return taken(pen, nPen, id, null); }
    static boolean refundIdTaken(String id) { return taken(ref, nRef, id, null); }
    static boolean clearanceIdTaken(String id) { return taken(clr, nClr, id, null); }

    static boolean paymentRefTaken(String reference) {
        for (int i = 0; i < nPay; i++) {
            if (pay[i].getPaymentReference().equalsIgnoreCase(reference)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------ capacity / add / replace
    private static ValidationException full(String what, int cap) {
        return new ValidationException("Storage is full: at most " + cap + " " + what
                + " can be saved. Existing data was not changed.");
    }

    /** Capacity message for a given kind, or null when there is room. */
    static String capacityProblem(Class<?> kind) {
        if (kind == IndividualTaxpayer.class && nInd >= ind.length) return "individual taxpayers (" + ind.length + ")";
        if (kind == CorporateTaxpayer.class && nCorp >= corp.length) return "corporate taxpayers (" + corp.length + ")";
        if (kind == RevenueOfficer.class && nOff >= off.length) return "revenue officers (" + off.length + ")";
        if (kind == TaxType.class && nTypes >= types.length) return "tax types (" + types.length + ")";
        if (kind == TaxObligation.class && nObl >= obl.length) return "obligations (" + obl.length + ")";
        if (kind == TaxDeclaration.class && nDecl >= decl.length) return "declarations (" + decl.length + ")";
        if (kind == TaxAssessment.class && nAsm >= asm.length) return "assessments (" + asm.length + ")";
        if (kind == TaxPayment.class && nPay >= pay.length) return "payments (" + pay.length + ")";
        if (kind == Penalty.class && nPen >= pen.length) return "penalties (" + pen.length + ")";
        if (kind == TaxRefund.class && nRef >= ref.length) return "refunds (" + ref.length + ")";
        if (kind == TaxClearance.class && nClr >= clr.length) return "clearances (" + clr.length + ")";
        return null;
    }

    static void add(Object o) throws ValidationException {
        String problem = capacityProblem(o.getClass());
        if (problem != null) {
            throw new ValidationException("Storage is full for " + problem + ". Existing data was not changed.");
        }
        if (o instanceof IndividualTaxpayer) ind[nInd++] = (IndividualTaxpayer) o;
        else if (o instanceof CorporateTaxpayer) corp[nCorp++] = (CorporateTaxpayer) o;
        else if (o instanceof RevenueOfficer) off[nOff++] = (RevenueOfficer) o;
        else if (o instanceof TaxType) types[nTypes++] = (TaxType) o;
        else if (o instanceof TaxObligation) obl[nObl++] = (TaxObligation) o;
        else if (o instanceof TaxDeclaration) decl[nDecl++] = (TaxDeclaration) o;
        else if (o instanceof TaxAssessment) asm[nAsm++] = (TaxAssessment) o;
        else if (o instanceof TaxPayment) pay[nPay++] = (TaxPayment) o;
        else if (o instanceof Penalty) pen[nPen++] = (Penalty) o;
        else if (o instanceof TaxRefund) ref[nRef++] = (TaxRefund) o;
        else if (o instanceof TaxClearance) clr[nClr++] = (TaxClearance) o;
        else throw new ValidationException("Unknown record type.");
    }

    /** Replaces a record in its array and re-points every reference to the old object. */
    static void replace(Object old, Object neu) throws ValidationException {
        boolean done = false;
        for (int i = 0; i < nInd && !done; i++) if (ind[i] == old) { ind[i] = (IndividualTaxpayer) neu; done = true; }
        for (int i = 0; i < nCorp && !done; i++) if (corp[i] == old) { corp[i] = (CorporateTaxpayer) neu; done = true; }
        for (int i = 0; i < nOff && !done; i++) if (off[i] == old) { off[i] = (RevenueOfficer) neu; done = true; }
        for (int i = 0; i < nTypes && !done; i++) if (types[i] == old) { types[i] = (TaxType) neu; done = true; }
        for (int i = 0; i < nObl && !done; i++) if (obl[i] == old) { obl[i] = (TaxObligation) neu; done = true; }
        for (int i = 0; i < nDecl && !done; i++) if (decl[i] == old) { decl[i] = (TaxDeclaration) neu; done = true; }
        for (int i = 0; i < nAsm && !done; i++) if (asm[i] == old) { asm[i] = (TaxAssessment) neu; done = true; }
        if (!done) {
            throw new ValidationException("The record to replace was not found; nothing was changed.");
        }
        repoint(old, neu);
    }

    private static void repoint(Object o, Object n) {
        for (int i = 0; i < nObl; i++) {
            if (obl[i].getTaxpayer() == o) obl[i].setTaxpayer((RegisteredTaxpayer) n);
            if (obl[i].getTaxType() == o) obl[i].setTaxType((TaxType) n);
        }
        for (int i = 0; i < nDecl; i++) if (decl[i].getObligation() == o) decl[i].setObligation((TaxObligation) n);
        for (int i = 0; i < nAsm; i++) if (asm[i].getDeclaration() == o) asm[i].setDeclaration((TaxDeclaration) n);
        for (int i = 0; i < nPay; i++) if (pay[i].getAssessment() == o) pay[i].setAssessment((TaxAssessment) n);
        for (int i = 0; i < nPen; i++) if (pen[i].getObligation() == o) pen[i].setObligation((TaxObligation) n);
        for (int i = 0; i < nRef; i++) {
            if (ref[i].getTaxpayer() == o) ref[i].setTaxpayer((RegisteredTaxpayer) n);
            if (ref[i].getAssessment() == o) ref[i].setAssessment((TaxAssessment) n);
            if (ref[i].getApprovedBy() == o) ref[i].setApprovedBy((RevenueOfficer) n);
        }
        for (int i = 0; i < nClr; i++) {
            if (clr[i].getTaxpayer() == o) clr[i].setTaxpayer((RegisteredTaxpayer) n);
            if (clr[i].getApprovedBy() == o) clr[i].setApprovedBy((RevenueOfficer) n);
        }
    }

    // ------------------------------------------------------------ bulk views
    static int total() {
        return nInd + nCorp + nOff + nTypes + nObl + nDecl + nAsm + nPay + nPen + nRef + nClr;
    }

    /** Every stored record as one Identifiable[] (used for search and reports). */
    static Identifiable[] all() {
        Identifiable[] r = new Identifiable[total()];
        int p = 0;
        System.arraycopy(ind, 0, r, p, nInd); p += nInd;
        System.arraycopy(corp, 0, r, p, nCorp); p += nCorp;
        System.arraycopy(off, 0, r, p, nOff); p += nOff;
        System.arraycopy(types, 0, r, p, nTypes); p += nTypes;
        System.arraycopy(obl, 0, r, p, nObl); p += nObl;
        System.arraycopy(decl, 0, r, p, nDecl); p += nDecl;
        System.arraycopy(asm, 0, r, p, nAsm); p += nAsm;
        System.arraycopy(pay, 0, r, p, nPay); p += nPay;
        System.arraycopy(pen, 0, r, p, nPen); p += nPen;
        System.arraycopy(ref, 0, r, p, nRef); p += nRef;
        System.arraycopy(clr, 0, r, p, nClr);
        return r;
    }

    /** True when the record matches the key by its id or by any business identifier. */
    static boolean matches(Identifiable r, String key) {
        String k = key.trim();
        if (r.getId().equalsIgnoreCase(k)) {
            return true;
        }
        if (r instanceof RegisteredTaxpayer) {
            RegisteredTaxpayer t = (RegisteredTaxpayer) r;
            return t.getTin().equals(k) || t.getLegalIdentifier().equalsIgnoreCase(k);
        }
        if (r instanceof RevenueOfficer) return ((RevenueOfficer) r).getStaffNumber().equalsIgnoreCase(k);
        if (r instanceof TaxType) return ((TaxType) r).getTaxCode().equalsIgnoreCase(k);
        if (r instanceof TaxPayment) return ((TaxPayment) r).getPaymentReference().equalsIgnoreCase(k);
        return false;
    }
}
