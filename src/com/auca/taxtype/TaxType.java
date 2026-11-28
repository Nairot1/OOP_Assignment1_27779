package com.auca.taxtype;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;

import java.math.BigDecimal;

/** A (fictional) kind of tax with an illustrative percentage rate. */
public class TaxType implements Identifiable, Validatable {
    private String taxTypeId;
    private String taxCode;
    private String taxName;
    private BigDecimal rate;
    private String filingFrequency;
    private boolean active;

    public TaxType(String taxTypeId, String taxCode, String taxName, BigDecimal rate,
                   String filingFrequency, boolean active) {
        this.taxTypeId = taxTypeId;
        this.taxCode = taxCode;
        this.taxName = taxName;
        this.rate = rate;
        this.filingFrequency = filingFrequency;
        this.active = active;
    }

    /** Constructor chaining: tax types are active unless stated otherwise. */
    public TaxType(String taxTypeId, String taxCode, String taxName, BigDecimal rate, String filingFrequency) {
        this(taxTypeId, taxCode, taxName, rate, filingFrequency, true);
    }

    public String getTaxTypeId() { return taxTypeId; }
    public String getTaxCode() { return taxCode; }
    public String getTaxName() { return taxName; }
    public BigDecimal getRate() { return rate; }
    public String getFilingFrequency() { return filingFrequency; }

    public void setTaxName(String taxName) { this.taxName = taxName; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public void setFilingFrequency(String filingFrequency) { this.filingFrequency = filingFrequency; }
    public void setActive(boolean active) { this.active = active; }

    /** expected tax = taxable x rate / 100, HALF_UP, 2 decimals. */
    public BigDecimal calculateTax(BigDecimal taxable) {
        return Rules.pct(taxable, rate);
    }

    @Override
    public String getId() { return taxTypeId; }

    @Override
    public String getDisplayName() { return taxCode + " - " + taxName; }

    @Override
    public boolean isActive() { return active; }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Tax type ID", taxTypeId, 3, 30);
        if (taxCode == null || !taxCode.matches("[A-Z0-9-]{2,20}")) {
            throw new ValidationException("Tax code must be 2-20 UPPERCASE letters, digits or hyphens.");
        }
        Rules.text("Tax name", taxName, 3, 60);
        Rules.rateValue("Tax rate", rate);
        Rules.oneOf("Filing frequency", filingFrequency, "MONTHLY", "QUARTERLY", "ANNUAL");
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX TYPE (illustrative rate) ---");
        Rules.show("Tax type ID", taxTypeId);
        Rules.show("Tax code", taxCode);
        Rules.show("Tax name", taxName);
        Rules.show("Rate (%)", rate.toPlainString());
        Rules.show("Filing frequency", filingFrequency);
        Rules.show("Active", active ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return taxTypeId + " | " + getDisplayName() + " | " + rate.toPlainString() + "% | " + filingFrequency
                + " | " + (active ? "ACTIVE" : "INACTIVE");
    }
}
