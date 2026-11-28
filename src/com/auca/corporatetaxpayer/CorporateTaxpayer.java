package com.auca.corporatetaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.main.Rules;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A company registered with the tax administration. The inherited TaxParty
 * fields (names, email, phone, date of birth) describe the CONTACT PERSON.
 */
public class CorporateTaxpayer extends RegisteredTaxpayer {
    private String companyRegistrationNo;
    private String legalName;
    private LocalDate incorporationDate;
    private String businessSector;
    private String authorizedRepresentative;
    private BigDecimal annualTurnover;

    public CorporateTaxpayer(String partyId, String firstName, String lastName, String email,
                             String phoneNumber, LocalDate dateOfBirth,
                             String tin, LocalDate registrationDate, String taxpayerStatus,
                             String district, String sector, String taxOffice,
                             String companyRegistrationNo, String legalName, LocalDate incorporationDate,
                             String businessSector, String authorizedRepresentative, BigDecimal annualTurnover) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                tin, registrationDate, taxpayerStatus, district, sector, taxOffice);
        this.companyRegistrationNo = companyRegistrationNo;
        this.legalName = legalName;
        this.incorporationDate = incorporationDate;
        this.businessSector = businessSector;
        this.authorizedRepresentative = authorizedRepresentative;
        this.annualTurnover = annualTurnover;
    }

    public String getCompanyRegistrationNo() { return companyRegistrationNo; }
    public String getLegalName() { return legalName; }
    public LocalDate getIncorporationDate() { return incorporationDate; }
    public String getBusinessSector() { return businessSector; }
    public String getAuthorizedRepresentative() { return authorizedRepresentative; }
    public BigDecimal getAnnualTurnover() { return annualTurnover; }

    public void setLegalName(String legalName) { this.legalName = legalName; }
    public void setIncorporationDate(LocalDate incorporationDate) { this.incorporationDate = incorporationDate; }
    public void setBusinessSector(String businessSector) { this.businessSector = businessSector; }
    public void setAuthorizedRepresentative(String rep) { this.authorizedRepresentative = rep; }
    public void setAnnualTurnover(BigDecimal annualTurnover) { this.annualTurnover = annualTurnover; }

    @Override
    public String getRoleDescription() { return "Corporate taxpayer"; }

    @Override
    public String getTaxpayerCategory() { return "CORPORATE"; }

    @Override
    public BigDecimal getTurnover() { return annualTurnover; }

    @Override
    public String getLegalIdentifier() { return companyRegistrationNo; }

    @Override
    public String getDisplayName() { return legalName; }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Rules.companyNo(companyRegistrationNo);
        Rules.text("Legal name", legalName, 3, 120);
        Rules.notFuture("Incorporation date", incorporationDate);
        if (!incorporationDate.isBefore(getRegistrationDate())) {
            throw new ValidationException("Incorporation date must precede the registration date.");
        }
        Rules.text("Business sector", businessSector, 2, 60);
        Rules.text("Authorized representative", authorizedRepresentative, 2, 60);
        Rules.moneyValue("Annual turnover", annualTurnover, false, true);
    }

    @Override
    public void printDetails() {
        System.out.println("  --- CORPORATE TAXPAYER (contact person in the TaxParty fields) ---");
        super.printDetails();
        Rules.show("Company reg. no.", companyRegistrationNo);
        Rules.show("Legal name", legalName);
        Rules.show("Incorporation date", incorporationDate);
        Rules.show("Business sector", businessSector);
        Rules.show("Authorized rep.", authorizedRepresentative);
        Rules.show("Annual turnover", Rules.m(annualTurnover));
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | REG " + companyRegistrationNo + " | turnover " + Rules.m(annualTurnover);
    }
}
