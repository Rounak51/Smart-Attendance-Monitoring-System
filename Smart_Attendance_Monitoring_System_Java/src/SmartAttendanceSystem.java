import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public class SmartAttendanceSystem extends JFrame {
    private static final String DATA_DIR = "data";
    private static final String STUDENTS_FILE = DATA_DIR + "/students.csv";
    private static final String ATTENDANCE_FILE = DATA_DIR + "/attendance.csv";

    private final DefaultTableModel studentModel = new DefaultTableModel(
            new String[]{"Student ID", "Name", "Course", "Semester"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel attendanceModel = new DefaultTableModel(
            new String[]{"Date", "Student ID", "Name", "Status"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JTable studentTable = new JTable(studentModel);
    private final JTable attendanceTable = new JTable(attendanceModel);
    private final JLabel totalLabel = new JLabel();
    private final JLabel presentLabel = new JLabel();
    private final JLabel absentLabel = new JLabel();

    public SmartAttendanceSystem() {
        setTitle("Smart Attendance Monitoring System");
        setSize(900, 600);
        setMinimumSize(new Dimension(760, 500));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        prepareFiles();
        loadStudents();
        loadAttendance();
        createUI();
        updateDashboard();
    }

    private void prepareFiles() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            if (!Files.exists(Paths.get(STUDENTS_FILE)))
                Files.write(Paths.get(STUDENTS_FILE), "id,name,course,semester\n".getBytes());
            if (!Files.exists(Paths.get(ATTENDANCE_FILE)))
                Files.write(Paths.get(ATTENDANCE_FILE), "date,id,name,status\n".getBytes());
        } catch (IOException e) {
            showError("Unable to create data files: " + e.getMessage());
        }
    }

    private void createUI() {
        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel title = new JLabel("Smart Attendance Monitoring System");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setForeground(new Color(35, 65, 95));
        main.add(title, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dashboard", dashboardPanel());
        tabs.addTab("Manage Students", studentsPanel());
        tabs.addTab("Mark Attendance", markAttendancePanel());
        tabs.addTab("Attendance Records", recordsPanel());
        main.add(tabs, BorderLayout.CENTER);

        JLabel footer = new JLabel("Java Swing Mini Project | Data stored locally in CSV files");
        main.add(footer, BorderLayout.SOUTH);
        setContentPane(main);
    }

    private JPanel dashboardPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 15, 15));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 20, 40, 20));
        panel.add(statCard(totalLabel, new Color(225, 239, 255)));
        panel.add(statCard(presentLabel, new Color(225, 245, 232)));
        panel.add(statCard(absentLabel, new Color(255, 235, 230)));
        return panel;
    }

    private JPanel statCard(JLabel label, Color color) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(color);
        card.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        label.setFont(new Font("Arial", Font.BOLD, 20));
        card.add(label);
        return card;
    }

    private JPanel studentsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel form = new JPanel(new GridLayout(2, 4, 8, 6));
        JTextField id = new JTextField();
        JTextField name = new JTextField();
        JTextField course = new JTextField();
        JTextField semester = new JTextField();

        form.add(new JLabel("Student ID"));
        form.add(new JLabel("Student Name"));
        form.add(new JLabel("Course"));
        form.add(new JLabel("Semester"));
        form.add(id);
        form.add(name);
        form.add(course);
        form.add(semester);

        JButton add = new JButton("Add Student");
        JButton delete = new JButton("Delete Selected");
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(delete);

        add.addActionListener(e -> {
            String sid = id.getText().trim();
            String sname = name.getText().trim();
            String scourse = course.getText().trim();
            String ssemester = semester.getText().trim();

            if (sid.isEmpty() || sname.isEmpty() || scourse.isEmpty() || ssemester.isEmpty()) {
                showError("Please fill in all student details.");
                return;
            }
            if (findStudent(sid) != null) {
                showError("A student with this ID already exists.");
                return;
            }
            String[] row = {clean(sid), clean(sname), clean(scourse), clean(ssemester)};
            studentModel.addRow(row);
            appendLine(STUDENTS_FILE, String.join(",", row));
            id.setText(""); name.setText(""); course.setText(""); semester.setText("");
            updateDashboard();
            JOptionPane.showMessageDialog(this, "Student added successfully.");
        });

        delete.addActionListener(e -> {
            int selected = studentTable.getSelectedRow();
            if (selected < 0) {
                showError("Select a student row first.");
                return;
            }
            String sid = studentModel.getValueAt(selected, 0).toString();
            studentModel.removeRow(selected);
            saveStudents();
            JOptionPane.showMessageDialog(this, "Student deleted. Previous attendance records are retained.");
            updateDashboard();
        });

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(studentTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel markAttendancePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> studentChoice = new JComboBox<>();
        JComboBox<String> statusChoice = new JComboBox<>(new String[]{"Present", "Absent"});
        JButton refresh = new JButton("Refresh Students");
        JButton mark = new JButton("Save Attendance");

        refresh.addActionListener(e -> refreshStudentChoices(studentChoice));
        refreshStudentChoices(studentChoice);

        controls.add(new JLabel("Student:"));
        controls.add(studentChoice);
        controls.add(new JLabel("Status:"));
        controls.add(statusChoice);
        controls.add(mark);
        controls.add(refresh);

        JLabel dateLabel = new JLabel("Attendance Date: " + LocalDate.now());
        mark.addActionListener(e -> {
            Object selected = studentChoice.getSelectedItem();
            if (selected == null) {
                showError("Please add a student before marking attendance.");
                return;
            }
            String sid = selected.toString().split(" - ", 2)[0];
            String[] student = findStudent(sid);
            if (student == null) {
                showError("Student not found. Refresh the student list.");
                return;
            }
            String date = LocalDate.now().toString();
            String status = statusChoice.getSelectedItem().toString();
            if (attendanceExists(date, sid)) {
                showError("Attendance for this student has already been saved today.");
                return;
            }
            String[] row = {date, sid, student[1], status};
            attendanceModel.addRow(row);
            appendLine(ATTENDANCE_FILE, String.join(",", row));
            updateDashboard();
            JOptionPane.showMessageDialog(this, "Attendance saved successfully.");
        });

        panel.add(dateLabel, BorderLayout.NORTH);
        panel.add(controls, BorderLayout.CENTER);
        return panel;
    }

    private JPanel recordsPanel() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JButton refresh = new JButton("Refresh Records");
        refresh.addActionListener(e -> {
            loadAttendance();
            updateDashboard();
        });
        panel.add(new JScrollPane(attendanceTable), BorderLayout.CENTER);
        panel.add(refresh, BorderLayout.SOUTH);
        return panel;
    }

    private void refreshStudentChoices(JComboBox<String> choice) {
        choice.removeAllItems();
        for (int i = 0; i < studentModel.getRowCount(); i++) {
            choice.addItem(studentModel.getValueAt(i, 0) + " - " + studentModel.getValueAt(i, 1));
        }
    }

    private String[] findStudent(String id) {
        for (int i = 0; i < studentModel.getRowCount(); i++) {
            if (studentModel.getValueAt(i, 0).toString().equalsIgnoreCase(id)) {
                return new String[] {
                    studentModel.getValueAt(i, 0).toString(),
                    studentModel.getValueAt(i, 1).toString(),
                    studentModel.getValueAt(i, 2).toString(),
                    studentModel.getValueAt(i, 3).toString()
                };
            }
        }
        return null;
    }

    private boolean attendanceExists(String date, String id) {
        for (int i = 0; i < attendanceModel.getRowCount(); i++) {
            if (attendanceModel.getValueAt(i, 0).toString().equals(date)
                    && attendanceModel.getValueAt(i, 1).toString().equalsIgnoreCase(id))
                return true;
        }
        return false;
    }

    private void loadStudents() {
        studentModel.setRowCount(0);
        try (BufferedReader br = Files.newBufferedReader(Paths.get(STUDENTS_FILE))) {
            String line;
            br.readLine();
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4) studentModel.addRow(parts);
            }
        } catch (IOException e) { showError("Could not load students: " + e.getMessage()); }
    }

    private void loadAttendance() {
        attendanceModel.setRowCount(0);
        try (BufferedReader br = Files.newBufferedReader(Paths.get(ATTENDANCE_FILE))) {
            String line;
            br.readLine();
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", -1);
                if (parts.length == 4) attendanceModel.addRow(parts);
            }
        } catch (IOException e) { showError("Could not load attendance: " + e.getMessage()); }
    }

    private void saveStudents() {
        try (PrintWriter out = new PrintWriter(new FileWriter(STUDENTS_FILE))) {
            out.println("id,name,course,semester");
            for (int i = 0; i < studentModel.getRowCount(); i++) {
                out.println(studentModel.getValueAt(i, 0) + "," + studentModel.getValueAt(i, 1)
                        + "," + studentModel.getValueAt(i, 2) + "," + studentModel.getValueAt(i, 3));
            }
        } catch (IOException e) { showError("Could not save students: " + e.getMessage()); }
    }

    private void appendLine(String file, String line) {
        try (FileWriter fw = new FileWriter(file, true)) {
            fw.write(line + System.lineSeparator());
        } catch (IOException e) { showError("Could not save data: " + e.getMessage()); }
    }

    private void updateDashboard() {
        int present = 0, absent = 0;
        String today = LocalDate.now().toString();
        for (int i = 0; i < attendanceModel.getRowCount(); i++) {
            if (attendanceModel.getValueAt(i, 0).toString().equals(today)) {
                if (attendanceModel.getValueAt(i, 3).toString().equals("Present")) present++;
                else absent++;
            }
        }
        totalLabel.setText("Total Students: " + studentModel.getRowCount());
        presentLabel.setText("Present Today: " + present);
        absentLabel.setText("Absent Today: " + absent);
    }

    private String clean(String value) {
        return value.replace(",", " ").replace("\n", " ").replace("\r", " ");
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SmartAttendanceSystem().setVisible(true));
    }
}
