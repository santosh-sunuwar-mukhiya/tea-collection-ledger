# Ilam Tea Leaf Collection Ledger

A Java 17 Swing desktop prototype for recording tea leaf collections and farmer payments in Ilam, Nepal. It uses plain Java classes and in-memory demo data, built with Apache ANT.

## Requirements

- JDK 17 or newer (including `javac`), configured in `JAVA_HOME` and `PATH`
- Apache ANT 1.9.8 or newer
- VS Code Java support is optional; install the **Extension Pack for Java** to use the Run button

Check the tools from a new terminal:

```sh
java -version
javac -version
ant -version
```

On macOS with Homebrew, install the tools and make the JDK visible to the terminal:

```sh
brew install openjdk ant
export JAVA_HOME="$(brew --prefix openjdk)/libexec/openjdk.jdk/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
```

If VS Code can run the app but the terminal reports `Unable to locate a Java Runtime`, check **Java: Configure Java Runtime** in VS Code. The debugger may be using a Java extension runtime that is separate from the shell's Java. On macOS, `/usr/bin/java` can exist as a launcher while no JDK is registered for terminal use; in that case, changing `PATH` alone is not enough. Install a JDK, then set `JAVA_HOME` to that JDK's home and add `$JAVA_HOME/bin` to `PATH`.

## Build and run

From the project folder:

```sh
ant clean
ant compile
ant run
```

Other useful targets:

```sh
ant test
ant jar
```

The runnable JAR is created at `dist/tea-collection-ledger.jar`; launch it with `java -jar dist/tea-collection-ledger.jar`. `ant clean` removes generated `build/` and `dist/` output.

In VS Code, open `src/Main.java` and select **Run** above `main` (or use **Run Java** from the editor context menu). VS Code must be configured to use JDK 17 or newer.

The ANT compiler targets Java 17, and `build.xml` uses only relative project paths; no machine-specific JDK or ANT installation paths are embedded in it.

## Demo sign-in

- Administrator: username `admin`, password `admin123`
- Farmer: enter the farmer ID only (for example `F001`). No password is required; the ID must match an existing farmer record.

This is classroom demonstration authentication only, not production security. The administrator
password is hard-coded in the controller, and a farmer ID is an identifier rather than a secret
password. The ledger file does not store user accounts, passwords, PINs, salts, or hashes.

The ledger is saved in `~/IlamTeaLedger/ledger.properties`, independently of the project folder.
On first startup, the application initializes demo data and saves it in format version 2. Later
startups restore the saved ledger. A valid version 1 ledger is migrated to version 2 immediately
during startup using an atomic file replacement, removing the legacy user and credential
properties while preserving the ledger data. If the file cannot be read, initialized, or migrated,
the application displays an error and does not open a dashboard, and an existing file is left
unchanged.

Successful farmer, grade, collection, and payment changes are saved automatically. A failed save
leaves the active in-memory ledger unchanged; the Swing interface reports that the change could not
be saved and was not applied. Persistence uses the Java properties format and the standard file
system only: no database or external library is required.

## Feature checklist

- [x] Ilam tea home page with current grade rates and role-specific sign-in
- [x] Classroom demo authentication: hard-coded admin credentials and farmer-ID-only access (not production security)
- [x] Version 2 persistent ledger format with automatic version 1 migration and no stored credentials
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