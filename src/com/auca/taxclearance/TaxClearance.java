package com.auca.taxclearance;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.revenueofficer.RevenueOfficer;

import java.time.LocalDate;

/** A (fictional) tax-clearance decision for a taxpayer. */
public class TaxClearance implements Identifiable, Validatable {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private String clearanceId;
    private RegisteredTaxpayer taxpayer;
    private LocalDate requestDate;
    private LocalDate expiryDate;
    private String status;
    private RevenueOfficer approvedBy;

    public TaxClearance(String clearanceId, RegisteredTaxpayer taxpayer, LocalDate requestDate,
                        LocalDate expiryDate, String status, RevenueOfficer approvedBy) {
        this.clearanceId = clearanceId;
        this.taxpayer = taxpayer;
        this.requestDate = requestDate;
        this.expiryDate = expiryDate;
        this.status = status;
        this.approvedBy = approvedBy;
    }

    public String getClearanceId() { return clearanceId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public LocalDate getRequestDate() { return requestDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getStatus() { return status; }
    public RevenueOfficer getApprovedBy() { return approvedBy; }

    public void setTaxpayer(RegisteredTaxpayer taxpayer) { this.taxpayer = taxpayer; }
    public void setApprovedBy(RevenueOfficer approvedBy) { this.approvedBy = approvedBy; }

    /** Records the officer's decision (eligibility is checked by the caller). */
    public void decide(String newStatus, RevenueOfficer officer) {
        this.status = newStatus;
        this.approvedBy = officer;
    }

    @Override
    public String getId() { return clearanceId; }

    @Override
    public String getDisplayName() { return "Clearance " + clearanceId; }

    /** A clearance is "active" when approved and not yet expired. */
    @Override
    public boolean isActive() { return APPROVED.equals(status) && expiryDate.isAfter(Rules.today()); }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Clearance ID", clearanceId, 3, 30);
        if (taxpayer == null) {
            throw new ValidationException("Clearance needs a registered taxpayer.");
        }
        Rules.notFuture("Request date", requestDate);
        if (expiryDate == null || !expiryDate.isAfter(requestDate)) {
            throw new ValidationException("Expiry date must be after the request date.");
        }
        Rules.oneOf("Clearance status", status, PENDING, APPROVED, REJECTED);
        if (APPROVED.equals(status) && approvedBy == null) {
            throw new ValidationException("An approved clearance must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX CLEARANCE ---");
        Rules.show("Clearance ID", clearanceId);
        Rules.show("Taxpayer", taxpayer.getTin() + " - " + taxpayer.getDisplayName());
        Rules.show("Request date", requestDate);
        Rules.show("Expiry date", expiryDate);
        Rules.show("Status", status);
        Rules.show("Approved by", approvedBy == null ? "(none)" : approvedBy.getStaffNumber() + " - " + approvedBy.getDisplayName());
    }

    @Override
    public String getSummary() {
        return clearanceId + " | TIN " + taxpayer.getTin() + " | " + requestDate + " -> " + expiryDate + " | "
                + status + (approvedBy == null ? "" : " by " + approvedBy.getStaffNumber());
    }
}
