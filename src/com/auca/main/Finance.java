package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxrefund.TaxRefund;

import java.math.BigDecimal;

/** Cross-record balance rules, written with loops over the occupied array entries only. */
final class Finance {
    static final BigDecimal ZERO = new BigDecimal("0.00");
    static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private Finance() {
    }

    static TaxDeclaration activeDeclaration(TaxObligation o) {
        for (int i = 0; i < Store.nDecl; i++) {
            TaxDeclaration d = Store.decl[i];
            if (d.getObligation() == o && d.isActive()) {
                return d;
            }
        }
        return null;
    }

    static TaxAssessment activeAssessment(TaxDeclaration d) {
        for (int i = 0; i < Store.nAsm; i++) {
            if (Store.asm[i].getDeclaration() == d && Store.asm[i].isActive()) {
                return Store.asm[i];
            }
        }
        return null;
    }

    static BigDecimal penalties(TaxObligation o) {
        BigDecimal sum = ZERO;
        for (int i = 0; i < Store.nPen; i++) {
            if (Store.pen[i].getObligation() == o) {
                sum = sum.add(Store.pen[i].getPenaltyAmount());
            }
        }
        return sum;
    }

    static BigDecimal paid(TaxAssessment a) {
        BigDecimal sum = ZERO;
        for (int i = 0; i < Store.nPay; i++) {
            if (Store.pay[i].getAssessment() == a) {
                sum = sum.add(Store.pay[i].getAmount());
            }
        }
        return sum;
    }

    /** assessment total + applicable penalties */
    static BigDecimal due(TaxAssessment a) {
        return a.getTotal().add(penalties(a.getDeclaration().getObligation()));
    }

    /** balance = assessment total + applicable penalties - confirmed payments (may be negative = credit) */
    static BigDecimal balance(TaxAssessment a) {
        return due(a).subtract(paid(a));
    }

    static BigDecimal outstanding(TaxAssessment a) {
        BigDecimal b = balance(a);
        return b.signum() < 0 ? ZERO : b;
    }

    static BigDecimal overpayment(TaxAssessment a) {
        BigDecimal b = balance(a);
        return b.signum() < 0 ? b.negate() : ZERO;
    }

    static BigDecimal refunded(TaxAssessment a) {
        BigDecimal sum = ZERO;
        for (int i = 0; i < Store.nRef; i++) {
            if (Store.ref[i].getAssessment() == a && TaxRefund.APPROVED.equals(Store.ref[i].getStatus())) {
                sum = sum.add(Store.ref[i].getRequestedAmount());
            }
        }
        return sum;
    }

    /** Verified overpayment still available for refund. */
    static BigDecimal availableOverpayment(TaxAssessment a) {
        BigDecimal r = overpayment(a).subtract(refunded(a));
        return r.signum() < 0 ? ZERO : r;
    }

    static boolean hasPendingRefund(TaxAssessment a) {
        for (int i = 0; i < Store.nRef; i++) {
            if (Store.ref[i].getAssessment() == a && TaxRefund.PENDING.equals(Store.ref[i].getStatus())) {
                return true;
            }
        }
        return false;
    }

    static boolean hasPayments(TaxAssessment a) {
        for (int i = 0; i < Store.nPay; i++) {
            if (Store.pay[i].getAssessment() == a) {
                return true;
            }
        }
        return false;
    }

    static boolean hasRefunds(TaxAssessment a) {
        for (int i = 0; i < Store.nRef; i++) {
            if (Store.ref[i].getAssessment() == a && !TaxRefund.REJECTED.equals(Store.ref[i].getStatus())) {
                return true;
            }
        }
        return false;
    }

    /** Returns "" when clearance is allowed, otherwise one line per blocking reason. */
    static String clearanceBlockers(RegisteredTaxpayer t) {
        StringBuilder sb = new StringBuilder();
        if (!t.isActive()) {
            sb.append("  - Taxpayer status is ").append(t.getTaxpayerStatus()).append(" (must be ACTIVE).\n");
        }
        for (int i = 0; i < Store.nObl; i++) {
            TaxObligation o = Store.obl[i];
            if (o.getTaxpayer() != t) {
                continue;
            }
            boolean overdue = o.isOverdue(Rules.today());
            TaxDeclaration d = activeDeclaration(o);
            if (d == null) {
                if (overdue) {
                    sb.append("  - Obligation ").append(o.getObligationId()).append(" is overdue (due ")
                            .append(o.getDueDate()).append(") and has no active declaration.\n");
                }
                continue;
            }
            if (TaxDeclaration.FILED.equals(d.getStatus()) || TaxDeclaration.LATE.equals(d.getStatus())) {
                sb.append("  - Declaration ").append(d.getDeclarationId()).append(" is unresolved (").append(d.getStatus())
                        .append(", not yet assessed).\n");
                continue;
            }
            TaxAssessment a = activeAssessment(d);
            if (a == null) {
                continue;
            }
            if (TaxAssessment.DRAFT.equals(a.getStatus())) {
                sb.append("  - Assessment ").append(a.getAssessmentId()).append(" is still DRAFT (unresolved).\n");
            } else if (outstanding(a).signum() > 0) {
                sb.append("  - Outstanding balance ").append(Rules.m(outstanding(a))).append(" on assessment ")
                        .append(a.getAssessmentId()).append(overdue ? " (overdue unpaid obligation " : " (obligation ")
                        .append(o.getObligationId()).append(").\n");
            }
        }
        return sb.toString();
    }
}
