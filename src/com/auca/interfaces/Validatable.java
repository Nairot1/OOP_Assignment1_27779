package com.auca.interfaces;

import com.auca.exceptions.ValidationException;

/** Anything that can validate itself, print itself and summarise itself. */
public interface Validatable {
    void validate() throws ValidationException;

    void printDetails();

    String getSummary();
}
