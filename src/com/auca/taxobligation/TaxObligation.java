package com.auca.taxobligation;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.taxtype.TaxType;

import java.time.LocalDate;

/** The duty of one taxpayer to file/pay one tax type for one period. */
public class TaxObligation implements Identifiable, Validatable {
    private String obligationId;
    private RegisteredTaxpayer taxpayer;
    private TaxType taxType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDate dueDate;

    public TaxObligation(String obligationId, RegisteredTaxpayer taxpayer, TaxType taxType,
                         LocalDate periodStart, LocalDate periodEnd, LocalDate dueDate) {
        this.obligationId = obligationId;
        this.taxpayer = taxpayer;
        this.taxType = taxType;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.dueDate = dueDate;
    }

    public String getObligationId() { return obligationId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public TaxType getTaxType() { return taxType; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public LocalDate getDueDate() { return dueDate; }

    public void setTaxpayer(RegisteredTaxpayer taxpayer) { this.taxpayer = taxpayer; }
    public void setTaxType(TaxType taxType) { this.taxType = taxType; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public boolean isOverdue(LocalDate today) {
        return dueDate.isBefore(today);
    }

    /** True when the given period intersects this obligation's period. */
    public boolean overlaps(LocalDate start, LocalDate end) {
        return !start.isAfter(periodEnd) && !end.isBefore(periodStart);
    }

    @Override
    public String getId() { return obligationId; }

    @Override
    public String getDisplayName() {
        return obligationId + " (" + taxType.getTaxCode() + " " + periodStart + ".." + periodEnd + ")";
    }

    @Override
    public boolean isActive() { return taxpayer.isActive() && taxType.isActive(); }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Obligation ID", obligationId, 3, 30);
        if (taxpayer == null) {
            throw new ValidationException("Obligation needs a registered taxpayer.");
        }
        if (taxType == null) {
            throw new ValidationException("Obligation needs a tax type.");
        }
        if (periodStart == null || periodEnd == null || dueDate == null) {
            throw new InvalidTaxPeriodException("Period start, period end and due date are required.");
        }
        if (periodStart.isAfter(periodEnd)) {
            throw new InvalidTaxPeriodException("Period start must be on or before period end.");
        }
        if (dueDate.isBefore(periodEnd)) {
            throw new InvalidTaxPeriodException("Due date must not precede period end.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX OBLIGATION ---");
        Rules.show("Obligation ID", obligationId);
        Rules.show("Taxpayer", taxpayer.getTin() + " - " + taxpayer.getDisplayName());
        Rules.show("Tax type", taxType.getDisplayName());
        Rules.show("Period start", periodStart);
        Rules.show("Period end", periodEnd);
        Rules.show("Due date", dueDate);
    }

    @Override
    public String getSummary() {
        return obligationId + " | TIN " + taxpayer.getTin() + " | " + taxType.getTaxCode() + " | period "
                + periodStart + ".." + periodEnd + " | due " + dueDate;
    }
}
