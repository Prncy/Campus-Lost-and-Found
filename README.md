# Campus Lost and Found Coordinator

**Course:** CS350 – Object-Oriented Programming in Java  
**Group:** 10

## Project overview

The Campus Lost and Found Coordinator is a Java Swing application that helps members of the campus community record, search and manage lost and found belongings.

## Features

- Student and campus staff registration and sign-in.
- First-run setup for the initial Coordinator/Admin account.
- Requests for additional Coordinator/Admin accounts, approved by an existing approved administrator.
- Passwords stored as salted PBKDF2 hashes rather than plain text.
- Record lost and found item reports.
- Search reports using case-insensitive keyword matching.
- View report details and report summaries.
- Track report ownership and status.
- Save and reload user accounts and reports using CSV files.
- Validate required fields and show user-friendly error messages.

## Administrator setup

On the first launch, select **Set up initial administrator** and create the first Coordinator/Admin account. This account is automatically approved.

After that, new Coordinator/Admin registrations remain pending until an existing approved administrator approves them. Pending administrators cannot sign in. Student and Campus Staff accounts are approved automatically.

## Project structure

```text
src/main/java/com/group10/lostandfound/
├── Main.java
├── AuthenticationService.java
├── CsvStorage.java
├── LostAndFoundSystem.java
├── Report.java
├── Student.java
├── User.java
└── UserSaver.java
```

- **Main:** starts the Swing interface and connects the application services.
- **AuthenticationService:** handles registration, login, logout and administrator approvals.
- **CsvStorage:** loads and saves user accounts and reports.
- **LostAndFoundSystem:** handles report creation, searching, viewing and status updates.
- **Report:** represents a lost or found report, including its owner and status.
- **User:** represents a system account and stores the password hash and role.
- **UserSaver:** keeps authentication logic independent of the CSV implementation.
- **Student:** retains the student information model from the original application.

## Compile and run

Install a JDK, open a terminal in the repository root, then run:

```bash
javac -d out src/main/java/com/group10/lostandfound/*.java
java -cp out com.group10.lostandfound.Main
```

The application creates `users.csv` and `reports.csv` in the working directory when they do not already exist. Keep these files in the same directory when reopening the application to retain saved data.

## Notes

- This is a coursework project demonstrating Java fundamentals, object-oriented programming, Swing GUI development, exception handling and file handling.
- Report matching uses straightforward keyword search; fuzzy matching is not implemented.
- CSV files are intended for the local coursework demonstration and are not a production database.

## Team

1. MAKETO MAKETO – GitHub Lead
2. Kambani J.T Mbewe – Testing Lead
3. VINESS BUPE – Documentation Lead
4. Prince Banda – Chief Developer
