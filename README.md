# OOP_Assignment1_27779
OOP Assignment on TAX ADMINISTRATION
# Tax Administration Management System (TAMS)

**Java / OOP Practical Assignment**

This project is a console-based Tax Administration Management System developed in Java. It is mainly for learning and demonstrating Java and OOP concepts.

> N.B: All tax rates, amounts, deadlines, and thresholds used in this project are fictional and are only for studying purposes (Assignment wise). They are not real tax laws.

     How to Run It

  In Linux / macOS

```bash
./build.sh
```

  In Windows

```bash
build.bat
```

You can also compile and run it manually:

```bash
find src -name "*.java" > sources.txt
javac -d out @sources.txt
java -cp out com.auca.main.Main
```

        Demo

To run the demo scenarios:

```bash
java -cp out com.auca.main.Main < demo_input.txt
```

     Project Structure

The project is divided into different packages:

- `com.auca.interfaces` – Contains `Identifiable` and `Validatable`.
- `com.auca.abstracts` – Contains the abstract classes `TaxParty` and `RegisteredTaxpayer`.
- `com.auca.individualtaxpayer` to `com.auca.taxclearance` – Contains the main classes used by the system.
- `com.auca.exceptions` – Contains the required custom exceptions.
- `com.auca.main` – Contains the main program and other system classes such as `Input`, `Rules`, `Store`, `Finance`, `Form`, `Forms`, and `Operations`.

     Main OOP Structure

The main inheritance structure is:

```text
TaxParty
   |
   +-- RegisteredTaxpayer
   |      |
   |      +-- IndividualTaxpayer
   |      |
   |      +-- CorporateTaxpayer
   |
   +-- RevenueOfficer
```

The other concrete classes implement `Identifiable` and `Validatable`.

    How the System Works

The system uses **arrays** to store data. It does not use collections or streams.

The forms are completed in four steps:

1. Identification and checking requirements
2. Entering details
3. Validation and calculations
4. Reviewing and saving

The system also allows the user to:

- Go `BACK`
- `CANCEL`
- Edit information using the field number
- Save information only after completing the form

If a required prerequisite is missing, the system gives the option to **Register Now** or **Cancel**.

The entered information is kept inside the form until it is saved.

      Exceptions

The system uses custom exceptions for validation errors.

Each exception contains the field number that caused the error, so the user only needs to enter that field again instead of restarting the whole form.

    Updating Information

The update option is available through **Menu 17**.

When information is updated, the system first validates the new information and then replaces the old object.

Any references connected to the old object are also updated.

     Corporate Taxpayer

For a corporate taxpayer, the inherited `TaxParty` information is used to store the details of the contact person.

      Tax Refund

A refund can happen when a confirmed assessment is reduced after the taxpayer has already made a payment.

The `TaxRefund` class also includes:

- `approvedBy`
- `decisionDate`

     Tax Clearance

A tax clearance can only be approved when:

- The taxpayer is **ACTIVE**
- There are no overdue unpaid obligations
- There are no unresolved declarations or assessments
- There is no outstanding confirmed balance

      Important Note

This project is made for **academic and practical learning purposes**. The tax rules and values used in the system are fictional and should not be considered official tax information.
