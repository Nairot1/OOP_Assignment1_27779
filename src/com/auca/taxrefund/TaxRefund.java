package com.auca.taxrefund;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A request to return a verified overpayment to a taxpayer. */
public class TaxRefund implements Identifiable, Validatable {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private String refundId;
    private RegisteredTaxpayer taxpayer;
    private TaxAssessment assessment;
    private BigDecimal requestedAmount;
    private LocalDate requestDate;
    private String status;
    // additional fields (allowed by the assignment): who decided and when
    private RevenueOfficer approvedBy;
    private LocalDate decisionDate;

    public TaxRefund(String refundId, RegisteredTaxpayer taxpayer, TaxAssessment assessment,
                     BigDecimal requestedAmount, LocalDate requestDate, String status) {
        this.refundId = refundId;
        this.taxpayer = taxpayer;
        this.assessment = assessment;
        this.requestedAmount = requestedAmount;
        this.requestDate = requestDate;
        this.status = status;
    }

    public String getRefundId() { return refundId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public TaxAssessment getAssessment() { return assessment; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public LocalDate getRequestDate() { return requestDate; }
    public String getStatus() { return status; }
    public RevenueOfficer getApprovedBy() { return approvedBy; }
    public LocalDate getDecisionDate() { return decisionDate; }

    public void setTaxpayer(RegisteredTaxpayer taxpayer) { this.taxpayer = taxpayer; }
    public void setAssessment(TaxAssessment assessment) { this.assessment = assessment; }
    public void setApprovedBy(RevenueOfficer approvedBy) { this.approvedBy = approvedBy; }

    /** Records the officer's decision (status must already have been validated by the caller). */
    public void decide(String newStatus, RevenueOfficer officer, LocalDate date) {
        this.status = newStatus;
        this.approvedBy = officer;
        this.decisionDate = date;
    }

    @Override
    public String getId() { return refundId; }

    @Override
    public String getDisplayName() { return "Refund " + refundId; }

    @Override
    public boolean isActive() { return !REJECTED.equals(status); }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Refund ID", refundId, 3, 30);
        if (taxpayer == null || assessment == null) {
            throw new ValidationException("Refund needs a taxpayer and a supporting assessment.");
        }
        if (assessment.getTaxpayer() != taxpayer) {
            throw new ValidationException("The assessment does not belong to this taxpayer.");
        }
        Rules.moneyValue("Requested amount", requestedAmount, false, false);
        Rules.notFuture("Request date", requestDate);
        Rules.oneOf("Refund status", status, PENDING, APPROVED, REJECTED);
        if (APPROVED.equals(status) && approvedBy == null) {
            throw new ValidationException("An approved refund must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX REFUND ---");
        Rules.show("Refund ID", refundId);
        Rules.show("Taxpayer", taxpayer.getTin() + " - " + taxpayer.getDisplayName());
        Rules.show("Assessment", assessment.getAssessmentId());
        Rules.show("Requested amount", Rules.m(requestedAmount));
        Rules.show("Request date", requestDate);
        Rules.show("Status", status);
        Rules.show("Decided by", approvedBy == null ? "(none)" : approvedBy.getStaffNumber() + " - " + approvedBy.getDisplayName());
        Rules.show("Decision date", decisionDate);
    }

    @Override
    public String getSummary() {
        return refundId + " | TIN " + taxpayer.getTin() + " | " + assessment.getAssessmentId() + " | "
                + Rules.m(requestedAmount) + " | " + requestDate + " | " + status;
    }
}
