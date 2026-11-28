package com.auca.abstracts;

import com.auca.exceptions.ValidationException;
import com.auca.main.Rules;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Abstract registered taxpayer (individual or corporate). Never instantiated directly. */
public abstract class RegisteredTaxpayer extends TaxParty {
    public static final String ACTIVE = "ACTIVE";
    public static final String SUSPENDED = "SUSPENDED";
    public static final String DEREGISTERED = "DEREGISTERED";

    private String tin;
    private LocalDate registrationDate;
    private String taxpayerStatus;
    private String district;
    private String sector;
    private String taxOffice;

    protected RegisteredTaxpayer(String partyId, String firstName, String lastName, String email,
                                 String phoneNumber, LocalDate dateOfBirth,
                                 String tin, LocalDate registrationDate, String taxpayerStatus,
                                 String district, String sector, String taxOffice) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth);
        this.tin = tin;
        this.registrationDate = registrationDate;
        this.taxpayerStatus = taxpayerStatus;
        this.district = district;
        this.sector = sector;
        this.taxOffice = taxOffice;
    }

    // ---- domain extensions every taxpayer type must provide
    public abstract String getTaxpayerCategory();

    public abstract BigDecimal getTurnover();

    public abstract String getLegalIdentifier();

    public String getTin() { return tin; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public String getTaxpayerStatus() { return taxpayerStatus; }
    public String getDistrict() { return district; }
    public String getSector() { return sector; }
    public String getTaxOffice() { return taxOffice; }

    public void setRegistrationDate(LocalDate registrationDate) { this.registrationDate = registrationDate; }
    public void setTaxpayerStatus(String taxpayerStatus) { this.taxpayerStatus = taxpayerStatus; }
    public void setDistrict(String district) { this.district = district; }
    public void setSector(String sector) { this.sector = sector; }
    public void setTaxOffice(String taxOffice) { this.taxOffice = taxOffice; }

    @Override
    public boolean isActive() {
        return ACTIVE.equals(taxpayerStatus);
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Rules.digits("TIN", tin, 9);
        Rules.notFuture("Registration date", registrationDate);
        if (!getDateOfBirth().isBefore(registrationDate)) {
            throw new ValidationException("Date of birth must precede the registration date.");
        }
        Rules.oneOf("Taxpayer status", taxpayerStatus, ACTIVE, SUSPENDED, DEREGISTERED);
        Rules.text("District", district, 2, 60);
        Rules.text("Sector", sector, 2, 60);
        Rules.text("Tax office", taxOffice, 2, 60);
    }

    @Override
    public void printDetails() {
        super.printDetails();
        Rules.show("TIN", tin);
        Rules.show("Registration date", registrationDate);
        Rules.show("Taxpayer status", taxpayerStatus);
        Rules.show("District", district);
        Rules.show("Sector", sector);
        Rules.show("Tax office", taxOffice);
    }

    @Override
    public String getSummary() {
        return "TIN " + tin + " | " + getDisplayName() + " | " + getTaxpayerCategory() + " | " + taxpayerStatus;
    }
}
