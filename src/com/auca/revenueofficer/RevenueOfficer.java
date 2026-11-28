package com.auca.revenueofficer;

import com.auca.abstracts.TaxParty;
import com.auca.exceptions.ValidationException;
import com.auca.main.Rules;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A staff member of the revenue authority who can approve refunds and clearances. */
public class RevenueOfficer extends TaxParty {
    private String staffNumber;
    private String department;
    private String role;
    private LocalDate hireDate;
    private BigDecimal approvalLimit;
    private boolean active;

    public RevenueOfficer(String partyId, String firstName, String lastName, String email,
                          String phoneNumber, LocalDate dateOfBirth,
                          String staffNumber, String department, String role, LocalDate hireDate,
                          BigDecimal approvalLimit, boolean active) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth);
        this.staffNumber = staffNumber;
        this.department = department;
        this.role = role;
        this.hireDate = hireDate;
        this.approvalLimit = approvalLimit;
        this.active = active;
    }

    /** Constructor chaining: a newly hired officer is active by default. */
    public RevenueOfficer(String partyId, String firstName, String lastName, String email,
                          String phoneNumber, LocalDate dateOfBirth,
                          String staffNumber, String department, String role, LocalDate hireDate,
                          BigDecimal approvalLimit) {
        this(partyId, firstName, lastName, email, phoneNumber, dateOfBirth,
                staffNumber, department, role, hireDate, approvalLimit, true);
    }

    public String getStaffNumber() { return staffNumber; }
    public String getDepartment() { return department; }
    public String getRole() { return role; }
    public LocalDate getHireDate() { return hireDate; }
    public BigDecimal getApprovalLimit() { return approvalLimit; }

    public void setDepartment(String department) { this.department = department; }
    public void setRole(String role) { this.role = role; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    public void setApprovalLimit(BigDecimal approvalLimit) { this.approvalLimit = approvalLimit; }
    public void setActive(boolean active) { this.active = active; }

    /** Role-specific behaviour: may this officer approve an amount? */
    public boolean canApprove(BigDecimal amount) {
        return active && amount != null && amount.compareTo(approvalLimit) <= 0;
    }

    @Override
    public String getRoleDescription() { return "Revenue officer (" + role + ")"; }

    @Override
    public String getDisplayName() { return "Officer " + super.getDisplayName(); }

    @Override
    public boolean isActive() { return active; }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Rules.id("Staff number", staffNumber, 3, 20);
        Rules.text("Department", department, 2, 60);
        Rules.text("Role", role, 2, 60);
        Rules.notFuture("Hire date", hireDate);
        if (!hireDate.isAfter(getDateOfBirth())) {
            throw new ValidationException("Hire date must be after the date of birth.");
        }
        Rules.moneyValue("Approval limit", approvalLimit, false, true);
    }

    @Override
    public void printDetails() {
        System.out.println("  --- REVENUE OFFICER ---");
        super.printDetails();
        Rules.show("Staff number", staffNumber);
        Rules.show("Department", department);
        Rules.show("Role", role);
        Rules.show("Hire date", hireDate);
        Rules.show("Approval limit", Rules.m(approvalLimit));
        Rules.show("Active", active ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return super.getSummary() + " | staff " + staffNumber + " | limit " + Rules.m(approvalLimit)
                + " | " + (active ? "ACTIVE" : "INACTIVE");
    }
}
