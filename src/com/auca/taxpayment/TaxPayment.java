package com.auca.taxpayment;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;
import com.auca.taxassessment.TaxAssessment;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A (possibly partial) payment against a CONFIRMED assessment. */
public class TaxPayment implements Identifiable, Validatable {
    private String paymentId;
    private TaxAssessment assessment;
    private String paymentReference;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private String paymentMethod;

    public TaxPayment(String paymentId, TaxAssessment assessment, String paymentReference,
                      BigDecimal amount, LocalDate paymentDate, String paymentMethod) {
        this.paymentId = paymentId;
        this.assessment = assessment;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentId() { return paymentId; }
    public TaxAssessment getAssessment() { return assessment; }
    public String getPaymentReference() { return paymentReference; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getPaymentMethod() { return paymentMethod; }

    public void setAssessment(TaxAssessment assessment) { this.assessment = assessment; }

    @Override
    public String getId() { return paymentId; }

    @Override
    public String getDisplayName() { return "Payment " + paymentReference; }

    @Override
    public boolean isActive() { return true; }

    @Override
    public void validate() throws ValidationException {
        Rules.id("Payment ID", paymentId, 3, 30);
        if (assessment == null) {
            throw new ValidationException("Payment needs an assessment.");
        }
        if (!TaxAssessment.CONFIRMED.equals(assessment.getStatus())) {
            throw new ValidationException("Payments require a CONFIRMED assessment.");
        }
        Rules.id("Payment reference", paymentReference, 3, 40);
        Rules.moneyValue("Payment amount", amount, false, false);
        Rules.notFuture("Payment date", paymentDate);
        Rules.oneOf("Payment method", paymentMethod, "CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD", "CHEQUE");
    }

    @Override
    public void printDetails() {
        System.out.println("  --- TAX PAYMENT ---");
        Rules.show("Payment ID", paymentId);
        Rules.show("Assessment", assessment.getAssessmentId() + " (total " + Rules.m(assessment.getTotal()) + ")");
        Rules.show("Taxpayer", assessment.getTaxpayer().getTin() + " - " + assessment.getTaxpayer().getDisplayName());
        Rules.show("Payment reference", paymentReference);
        Rules.show("Amount", Rules.m(amount));
        Rules.show("Payment date", paymentDate);
        Rules.show("Payment method", paymentMethod);
    }

    @Override
    public String getSummary() {
        return paymentId + " | ref " + paymentReference + " | " + assessment.getAssessmentId() + " | "
                + Rules.m(amount) + " | " + paymentDate + " | " + paymentMethod;
    }
}
