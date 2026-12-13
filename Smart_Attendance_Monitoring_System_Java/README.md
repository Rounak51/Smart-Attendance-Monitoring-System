# Smart Attendance Monitoring System (Java)

## Project overview
A beginner-friendly desktop mini project built with Java Swing. It allows a college/teacher to:
- Add and delete student records
- Mark each student's attendance as Present or Absent
- Prevent duplicate attendance entries for the same student on the same date
- View attendance records
- See a dashboard with total students and today's present/absent counts

## Technologies
- Java (JDK 8 or later)
- Java Swing (GUI)
- CSV files for local data storage

## Requirements
Install JDK 8 or later. No external libraries or database installation is needed.

## How to run in Windows (VS Code / Command Prompt)
1. Extract the ZIP file.
2. Open the extracted `Smart_Attendance_Monitoring_System_Java` folder in VS Code.
3. Open Terminal and run:

   ```bash
   javac -d out src/SmartAttendanceSystem.java
   java -cp out SmartAttendanceSystem
   ```

4. The application window will open. Add students first, then open **Mark Attendance**.

You can also compile from the project folder using any Java IDE.

## Data storage
The program automatically creates:
- `data/students.csv`
- `data/attendance.csv`

These files store the records locally. Keep the `data` folder with the project. The CSV files can be opened in spreadsheet software.

## Important notes
- This is an academic demonstration project, not a production attendance platform.
- Student IDs must be unique.
- The current version records one attendance status per student per calendar day.
- Names and course fields containing commas are simplified to spaces so the CSV format remains readable.

## Suggested future enhancements
- Admin login and password protection
- Attendance percentage reports
- Search and date filters
- MySQL database integration
- Export monthly reports to PDF or Excel
- QR-code based attendance
