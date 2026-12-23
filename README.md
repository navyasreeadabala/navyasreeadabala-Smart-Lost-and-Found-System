# Smart Lost & Found System

Smart Lost & Found System using Java, JDBC, and MySQL with automatic background matching.

## Files
- `DatabaseSetup.java` — Creates `lost_found_db` and the `items` table
- `main.java` — Console application (OOP, custom exceptions, multithreading, JDBC)
- `Smart_Lost_and_Found_Documentation.docx` — Lab documentation
- `Smart_Lost_and_Found_Project_Report (1).pdf` — Project report
- `Smart_Lost_and_Found_System_PPT.pptx` — Presentation slides
- `JDBCMySQL.pdf` — JDBC setup reference

## Prerequisites
- JDK 8+ (JDK 17 recommended)
- MySQL Server 8.x running on port `3306`
- MySQL Connector/J JAR (e.g., `mysql-connector-j-8.4.0.jar`) in `lib/`

## Setup & Run
1. Replace `"YOUR_PASSWORD"` in `DatabaseSetup.java` and `main.java` with your MySQL root password (or move it to an environment variable).
2. Compile and initialize the database:
   ```powershell
   javac -cp "bin;lib/*" -d bin DatabaseSetup.java
   java -cp "bin;lib/*" DatabaseSetup
   ```
3. Compile and run the app:
   ```powershell
   javac -cp "bin;lib/*" -d bin main.java
   java -cp "bin;lib/*" Main
   ```
