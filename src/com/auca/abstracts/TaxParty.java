package com.auca.abstracts;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Rules;

import java.time.LocalDate;

/**
 * Abstract root of every person/organisation known to the tax administration.
 * Implements both mandatory interfaces. Never instantiated directly.
 */
public abstract class TaxParty implements Identifiable, Validatable {
    private String partyId;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;

    protected TaxParty(String partyId, String firstName, String lastName, String email,
                       String phoneNumber, LocalDate dateOfBirth) {
        this.partyId = partyId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.dateOfBirth = dateOfBirth;
    }

    /** Domain extension (abstract class contract): short role label of the party. */
    public abstract String getRoleDescription();

    public String getPartyId() { return partyId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhoneNumber() { return phoneNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }

    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setEmail(String email) { this.email = email; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    // ---- Identifiable
    @Override
    public String getId() { return partyId; }

    @Override
    public String getDisplayName() { return firstName + " " + lastName; }

    @Override
    public boolean isActive() { return true; }

    // ---- Validatable
    @Override
    public void validate() throws ValidationException {
        Rules.id("Party ID", partyId, 4, 30);
        Rules.text("First name", firstName, 2, 60);
        Rules.text("Last name", lastName, 2, 60);
        Rules.email(email);
        Rules.phone(phoneNumber);
        Rules.notFuture("Date of birth", dateOfBirth);
    }

    @Override
    public void printDetails() {
        Rules.show("Party ID", partyId);
        Rules.show("First name", firstName);
        Rules.show("Last name", lastName);
        Rules.show("Email", email);
        Rules.show("Phone number", phoneNumber);
        Rules.show("Date of birth", dateOfBirth);
    }

    @Override
    public String getSummary() {
        return partyId + " | " + getDisplayName() + " | " + getRoleDescription();
    }
}
