# Ilam Tea Leaf Collection Ledger

A Java 17 Swing desktop prototype for recording tea leaf collections and farmer payments in Ilam, Nepal. It uses plain Java classes and in-memory demo data; there are no external libraries or build tools.

## Requirements

- JDK 17 or newer (including `javac`)
- VS Code Java support is optional; install the **Extension Pack for Java** to use the Run button

## Compile and run

Open a terminal at the project folder and run:

```sh
mkdir -p out
javac -d out $(find src -name "*.java")
java -cp out Main
```

In VS Code, open `src/Main.java` and select **Run** above `main` (or use **Run Java** from the editor context menu). VS Code must be configured to use JDK 17 or newer.

To run the small algorithm self-check after compiling:

```sh
java -cp out algorithms.AlgorithmsTest
```

## Demo sign-in

- Administrator: username `admin`, password `admin123`
- Farmers: username is the farmer ID (`F001` through `F012`), password `1234`

The ledger is held in memory and resets to the demo seed data when the application restarts.

## Feature checklist

- [x] Ilam tea home page with current grade rates and role-specific sign-in
- [x] Role validation through an in-memory username `HashMap`
- [x] Admin overview with farmer count, today's totals, pending balance, and latest records
- [x] Farmer add/edit/delete with unique IDs, phone/date validation, and delete confirmation
- [x] Farmer name and ID searches, plus name and total-quantity sorting
- [x] Four editable tea grades with current rates
- [x] Daily collection entry with rate snapshot and automatic amount calculation
- [x] Collection date filtering, sorting, and confirmed deletion
- [x] Payments by Cash, Bank Transfer, or eSewa; unpaid records are marked paid together
- [x] Farmer-only profile, sales, earnings, payment totals, and current rates
- [x] Hand-written linear search, binary search, bubble sort, and merge sort with timing labels
- [x] 12 seeded Ilam farmers and approximately 60 records spanning the last 14 days