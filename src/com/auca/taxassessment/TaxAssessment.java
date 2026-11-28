package com.auca.taxassessment;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.taxdeclaration.TaxDeclaration;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The tax authority's computation of what is owed for a declaration. */
public class TaxAssessment implements Identifiable, Validatable {
    public static final String DRAFT = "DRAFT";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";

    private String assessmentId;
    private TaxDeclaration declaration;
    private BigDecimal assessedTax;
    private BigDecimal adjustmentAmount;
    private LocalDate assessmentDate;
    private String status;

    public TaxAssessment(String assessmentId, TaxDeclaration declaration, BigDecimal assessedTax,
                         BigDecimal adjustmentAmount, LocalDate assessmentDate, String status) {
        this.assessmentId = assessmentId;
        this.declaration = declaration;
        this.assessedTax = assessedTax;
        this.adjustmentAmount = adjustmentAmount;
        this.assessmentDate = assessmentDate;
        this.status = status;
    }

    public String getAssessmentId() { return assessmentId; }
    public TaxDeclaration getDeclaration() { return declaration; }
    public BigDecimal getAssessedTax() { return assessedTax; }
    public BigDecimal getAdjustmentAmount() { return adjustmentAmount; }
    public LocalDate getAssessmentDate() { return assessmentDate; }
    public String getStatus() { return status; }

    public void setDeclaration(TaxDeclaration declaration) { this.declaration = declaration; }
    public void setStatus(String status) { this.status = status; }

    public RegisteredTaxpayer getTaxpayer() { return declaration.getTaxpayer(); }

    /** Assessment total = assessedTax + adjustmentAmount. */
    public BigDecimal getTotal() { return assessedTax.add(adjustmentAmount); }

    @Override
    public String getId() { return assessmentId; }

    @Override
    public String getDisplayName() { return "Assessment " + assessmentId; }

    @Override
    public boolean isActive() { return !CANCELLED.equals(status); }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Assessment ID", assessmentId, 3, 30);
        if (declaration == null) {
            throw new ValidationException("Assessment needs a declaration.");
        }
        if (TaxDeclaration.REJECTED.equals(declaration.getStatus())) {
            throw new ValidationException("A rejected declaration cannot be assessed.");
        }
        Rules.moneyValue("Assessed tax", assessedTax, false, true);
        Rules.moneyValue("Adjustment amount", adjustmentAmount, true, true);
        if (getTotal().signum() < 0) {
            throw new InvalidTaxCalculationException("Assessment total cannot be negative.");
        }
        Rules.notFuture("Assessment date", assessmentDate);
        Rules.oneOf("Assessment status", status, DRAFT, CONFIRMED, CANCELLED);
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX ASSESSMENT ---");
        Rules.show("Assessment ID", assessmentId);
        Rules.show("Declaration", declaration.getDeclarationId() + " (tax " + Rules.m(declaration.getDeclaredTax()) + ")");
        Rules.show("Taxpayer", getTaxpayer().getTin() + " - " + getTaxpayer().getDisplayName());
        Rules.show("Assessed tax", Rules.m(assessedTax));
        Rules.show("Adjustment amount", Rules.m(adjustmentAmount));
        Rules.show("Total (assessed+adjust.)", Rules.m(getTotal()));
        Rules.show("Assessment date", assessmentDate);
        Rules.show("Status", status);
    }

    @Override
    public String getSummary() {
        return assessmentId + " | " + declaration.getDeclarationId() + " | TIN " + getTaxpayer().getTin()
                + " | total " + Rules.m(getTotal()) + " | " + assessmentDate + " | " + status;
    }
}
