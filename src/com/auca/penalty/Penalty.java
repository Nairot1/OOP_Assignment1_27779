package com.auca.penalty;

import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.taxobligation.TaxObligation;

import java.math.BigDecimal;

/** A fictional penalty = baseAmount x penaltyRate / 100 (HALF_UP, 2 decimals). */
public class Penalty implements Identifiable, Validatable {
    public static final String LATE_FILING = "LATE_FILING";
    public static final String LATE_PAYMENT = "LATE_PAYMENT";

    private String penaltyId;
    private TaxObligation obligation;
    private String penaltyType;
    private BigDecimal baseAmount;
    private BigDecimal penaltyRate;
    private BigDecimal penaltyAmount;

    public Penalty(String penaltyId, TaxObligation obligation, String penaltyType,
                   BigDecimal baseAmount, BigDecimal penaltyRate, BigDecimal penaltyAmount) {
        this.penaltyId = penaltyId;
        this.obligation = obligation;
        this.penaltyType = penaltyType;
        this.baseAmount = baseAmount;
        this.penaltyRate = penaltyRate;
        this.penaltyAmount = penaltyAmount;
    }

    public String getPenaltyId() { return penaltyId; }
    public TaxObligation getObligation() { return obligation; }
    public String getPenaltyType() { return penaltyType; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getPenaltyRate() { return penaltyRate; }
    public BigDecimal getPenaltyAmount() { return penaltyAmount; }

    public void setObligation(TaxObligation obligation) { this.obligation = obligation; }

    @Override
    public String getId() { return penaltyId; }

    @Override
    public String getDisplayName() { return penaltyType + " penalty " + penaltyId; }

    @Override
    public boolean isActive() { return true; }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Penalty ID", penaltyId, 3, 30);
        if (obligation == null) {
            throw new ValidationException("Penalty needs an obligation.");
        }
        Rules.oneOf("Penalty type", penaltyType, LATE_FILING, LATE_PAYMENT);
        Rules.moneyValue("Base amount", baseAmount, false, false);
        Rules.rateValue("Penalty rate", penaltyRate);
        Rules.moneyValue("Penalty amount", penaltyAmount, false, false);
        if (Rules.pct(baseAmount, penaltyRate).compareTo(penaltyAmount) != 0) {
            throw new InvalidTaxCalculationException("Penalty amount must equal base x rate / 100 (HALF_UP, 2 decimals).");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  --- PENALTY (illustrative) ---");
        Rules.show("Penalty ID", penaltyId);
        Rules.show("Obligation", obligation.getDisplayName());
        Rules.show("Taxpayer", obligation.getTaxpayer().getTin() + " - " + obligation.getTaxpayer().getDisplayName());
        Rules.show("Penalty type", penaltyType);
        Rules.show("Base amount", Rules.m(baseAmount));
        Rules.show("Penalty rate (%)", penaltyRate.toPlainString());
        Rules.show("Penalty amount", Rules.m(penaltyAmount));
    }

    @Override
    public String getSummary() {
        return penaltyId + " | " + obligation.getObligationId() + " | " + penaltyType + " | base "
                + Rules.m(baseAmount) + " @ " + penaltyRate.toPlainString() + "% = " + Rules.m(penaltyAmount);
    }
}
