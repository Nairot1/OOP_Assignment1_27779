package com.auca.individualtaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.main.Rules;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A natural person registered with the tax administration. */
public class IndividualTaxpayer extends RegisteredTaxpayer {
    private String nationalId;
    private String occupation;
    private String businessName;
    private LocalDate businessStartDate;
    private BigDecimal annualTurnover;
    private boolean resident;

    public IndividualTaxpayer(String partyId, String firstName, String lastName, String email,
                              String phoneNumber, LocalDate dateOfBirth,
                              String tin, LocalDate registrationDate, String taxpayerStatus,
                              String district, String sector, String taxOffice,
                              String nationalId, String occupation, String businessName,
                              LocalDate businessStartDate, BigDecimal annualTurnover, boolean resident) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                tin, registrationDate, taxpayerStatus, district, sector, taxOffice);
        this.nationalId = nationalId;
        this.occupation = occupation;
        this.businessName = businessName;
        this.businessStartDate = businessStartDate;
        this.annualTurnover = annualTurnover;
        this.resident = resident;
    }

    /** Constructor chaining: a salaried resident with no business and zero turnover. */
    public IndividualTaxpayer(String partyId, String firstName, String lastName, String email,
                              String phoneNumber, LocalDate dateOfBirth,
                              String tin, LocalDate registrationDate, String taxpayerStatus,
                              String district, String sector, String taxOffice,
                              String nationalId, String occupation) {
        this(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                tin, registrationDate, taxpayerStatus, district, sector, taxOffice,
                nationalId, occupation, "", null, new BigDecimal("0.00"), true);
    }

    public String getNationalId() { return nationalId; }
    public String getOccupation() { return occupation; }
    public String getBusinessName() { return businessName; }
    public LocalDate getBusinessStartDate() { return businessStartDate; }
    public BigDecimal getAnnualTurnover() { return annualTurnover; }
    public boolean isResident() { return resident; }

    public void setOccupation(String occupation) { this.occupation = occupation; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public void setBusinessStartDate(LocalDate businessStartDate) { this.businessStartDate = businessStartDate; }
    public void setAnnualTurnover(BigDecimal annualTurnover) { this.annualTurnover = annualTurnover; }
    public void setResident(boolean resident) { this.resident = resident; }

    @Override
    public String getRoleDescription() { return "Individual taxpayer"; }

    @Override
    public String getTaxpayerCategory() { return "INDIVIDUAL"; }

    @Override
    public BigDecimal getTurnover() { return annualTurnover; }

    @Override
    public String getLegalIdentifier() { return nationalId; }

    @Override
    public String getDisplayName() {
        boolean hasBiz = businessName != null && !businessName.trim().isEmpty();
        return super.getDisplayName() + (hasBiz ? " (t/a " + businessName + ")" : "");
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Rules.digits("National ID", nationalId, 16);
        Rules.text("Occupation", occupation, 2, 60);
        boolean hasName = businessName != null && !businessName.trim().isEmpty();
        if (hasName) {
            Rules.text("Business name", businessName, 2, 120);
            if (businessStartDate == null) {
                throw new ValidationException("Business start date is required when a business name is given.");
            }
        }
        if (businessStartDate != null) {
            if (!hasName) {
                throw new ValidationException("Business name is required when a business start date is given.");
            }
            if (!businessStartDate.isBefore(getRegistrationDate())) {
                throw new ValidationException("Business start date must precede the registration date.");
            }
        }
        Rules.moneyValue("Annual turnover", annualTurnover, false, true);
    }

    @Override
    public void printDetails() {
        System.out.println("  --- INDIVIDUAL TAXPAYER ---");
        super.printDetails();
        Rules.show("National ID", nationalId);
        Rules.show("Occupation", occupation);
        Rules.show("Business name", Rules.s(businessName));
        Rules.show("Business start date", businessStartDate);
        Rules.show("Annual turnover", Rules.m(annualTurnover));
        Rules.show("Resident", resident ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | NID " + nationalId + " | turnover " + Rules.m(annualTurnover);
    }
}
