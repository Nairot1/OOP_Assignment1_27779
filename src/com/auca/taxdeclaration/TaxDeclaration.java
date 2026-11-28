package com.auca.taxdeclaration;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.taxobligation.TaxObligation;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A taxpayer's return for one obligation. */
public class TaxDeclaration implements Identifiable, Validatable {
    public static final String FILED = "FILED";
    public static final String LATE = "LATE";
    public static final String ASSESSED = "ASSESSED";
    public static final String REJECTED = "REJECTED";
    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private String declarationId;
    private TaxObligation obligation;
    private LocalDate filingDate;
    private BigDecimal taxableAmount;
    private BigDecimal declaredTax;
    private String status;

    public TaxDeclaration(String declarationId, TaxObligation obligation, LocalDate filingDate,
                          BigDecimal taxableAmount, BigDecimal declaredTax, String status) {
        this.declarationId = declarationId;
        this.obligation = obligation;
        this.filingDate = filingDate;
        this.taxableAmount = taxableAmount;
        this.declaredTax = declaredTax;
        this.status = status;
    }

    public String getDeclarationId() { return declarationId; }
    public TaxObligation getObligation() { return obligation; }
    public LocalDate getFilingDate() { return filingDate; }
    public BigDecimal getTaxableAmount() { return taxableAmount; }
    public BigDecimal getDeclaredTax() { return declaredTax; }
    public String getStatus() { return status; }

    public void setObligation(TaxObligation obligation) { this.obligation = obligation; }
    public void setStatus(String status) { this.status = status; }
    public void setFilingDate(LocalDate filingDate) { this.filingDate = filingDate; }
    public void setTaxableAmount(BigDecimal taxableAmount) { this.taxableAmount = taxableAmount; }
    public void setDeclaredTax(BigDecimal declaredTax) { this.declaredTax = declaredTax; }

    public RegisteredTaxpayer getTaxpayer() { return obligation.getTaxpayer(); }

    /** Late means filed after the obligation's due date (the filing date is never altered). */
    public boolean isLate() {
        return filingDate.isAfter(obligation.getDueDate());
    }

    public BigDecimal expectedTax() {
        return obligation.getTaxType().calculateTax(taxableAmount);
    }

    @Override
    public String getId() { return declarationId; }

    @Override
    public String getDisplayName() { return "Declaration " + declarationId; }

    @Override
    public boolean isActive() { return !REJECTED.equals(status); }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Declaration ID", declarationId, 3, 30);
        if (obligation == null) {
            throw new ValidationException("Declaration needs an obligation.");
        }
        Rules.notFuture("Filing date", filingDate);
        Rules.moneyValue("Taxable amount", taxableAmount, false, true);
        Rules.moneyValue("Declared tax", declaredTax, false, true);
        Rules.oneOf("Declaration status", status, FILED, LATE, ASSESSED, REJECTED);
        BigDecimal expected = expectedTax();
        if (expected.subtract(declaredTax).abs().compareTo(TOLERANCE) > 0) {
            throw new InvalidTaxCalculationException("Declared tax " + Rules.m(declaredTax)
                    + " does not match expected " + Rules.m(expected) + " (taxable x rate / 100).");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX DECLARATION ---");
        Rules.show("Declaration ID", declarationId);
        Rules.show("Obligation", obligation.getDisplayName());
        Rules.show("Taxpayer", getTaxpayer().getTin() + " - " + getTaxpayer().getDisplayName());
        Rules.show("Filing date", filingDate + (isLate() ? "  (after due date " + obligation.getDueDate() + ")" : ""));
        Rules.show("Taxable amount", Rules.m(taxableAmount));
        Rules.show("Declared tax", Rules.m(declaredTax));
        Rules.show("Status", status);
    }

    @Override
    public String getSummary() {
        return declarationId + " | " + obligation.getObligationId() + " | TIN " + getTaxpayer().getTin()
                + " | filed " + filingDate + " | taxable " + Rules.m(taxableAmount) + " | tax "
                + Rules.m(declaredTax) + " | " + status;
    }
}
