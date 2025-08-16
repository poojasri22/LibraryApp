import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.*;
import java.util.Scanner;

public class LibraryOperations {
    static String url = "jdbc:mysql://localhost:3306/LibraryDB";
    static String user = "root"; // Change to your MySQL username
    static String password = "Pooja2245#"; // Change to your MySQL password

    // ---------------- CRUD Operations ----------------

    // 1. Add Book
    public static void addBook(String title, String author, int total, int available) {
        String sql = "INSERT INTO Books (title, author, total_copies, available_copies) VALUES (?, ?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.setInt(3, total);
            ps.setInt(4, available);
            ps.executeUpdate();
            System.out.println("✅ Book added successfully!");
            generateAllReports();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 2. Return Book
    public static void returnBook(int issueId, String returnDate) {
        String sql = "UPDATE IssueLogs SET return_date = ? WHERE issue_id = ?";
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(returnDate));
            ps.setInt(2, issueId);
            ps.executeUpdate();
            System.out.println("✅ Book marked as returned!");
            generateAllReports();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 3. Delete Book
    public static void deleteBook(int bookId) {
        String sql = "DELETE FROM Books WHERE book_id = ?";
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("✅ Book deleted successfully!");
            } else {
                System.out.println("❌ Book ID not found.");
            }
            generateAllReports();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 4. Search Book
    public static void searchBook(String keyword) {
        String sql = "SELECT * FROM Books WHERE title LIKE ?";
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();

            boolean found = false;
            System.out.println("\n--- Search Results ---");
            while (rs.next()) {
                found = true;
                System.out.println(
                    "ID: " + rs.getInt("book_id") +
                    ", Title: " + rs.getString("title") +
                    ", Author: " + rs.getString("author") +
                    ", Available: " + rs.getInt("available_copies")
                );
            }
            if (!found) {
                System.out.println("❌ No books found with that keyword.");
            }
            generateAllReports();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // 5. Issue Book
    public static void issueBook(int bookId, int studentId, String issueDate) {
        String sql = "INSERT INTO IssueLogs (book_id, student_id, issue_date) VALUES (?, ?, ?)";
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, bookId);
            ps.setInt(2, studentId);
            ps.setDate(3, Date.valueOf(issueDate));
            ps.executeUpdate();
            System.out.println("✅ Book issued successfully!");
            generateAllReports();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ---------------- Report Generator ----------------
    public static void exportQueryToCSV(String sql, String outputCsvPath) {
        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql);
             FileWriter fw = new FileWriter(outputCsvPath);
             PrintWriter pw = new PrintWriter(fw)) {

            ResultSetMetaData md = rs.getMetaData();
            int columns = md.getColumnCount();

            // Write header
            for (int i = 1; i <= columns; i++) {
                pw.print(md.getColumnLabel(i));
                if (i < columns) pw.print(",");
            }
            pw.println();

            // Write rows
            while (rs.next()) {
                for (int i = 1; i <= columns; i++) {
                    String val = rs.getString(i);
                    if (val != null) {
                        val = val.replaceAll("\"", "\"\"");
                        if (val.contains(",") || val.contains("\"") || val.contains("\n")) {
                            val = "\"" + val + "\"";
                        }
                    }
                    pw.print(val == null ? "" : val);
                    if (i < columns) pw.print(",");
                }
                pw.println();
            }

            pw.flush();
            System.out.println("📄 Report saved to: " + outputCsvPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ---------------- Generate All Reports ----------------
    public static void generateAllReports() {
        System.out.println("\n📊 Generating all reports...");

        exportQueryToCSV(
            "SELECT il.issue_id, s.student_id, s.name AS student_name,b.book_id, b.title AS book_title, b.author, il.issue_date, il.return_date " +
            "FROM IssueLogs il JOIN Students s ON il.student_id = s.student_id JOIN Books b ON il.book_id = b.book_id ORDER BY il.issue_date DESC",
            "IssuedBooksReport.csv"
        );

        exportQueryToCSV(
            "SELECT s.student_id, s.name, b.title, il.issue_date FROM IssueLogs il JOIN Students s ON il.student_id = s.student_id JOIN Books b ON il.book_id = b.book_id WHERE il.return_date IS NULL",
            "NotReturnedBooks.csv"
        );

        exportQueryToCSV(
            "SELECT il.issue_id, s.student_id, s.name AS student_name, b.book_id, b.title, il.issue_date, DATEDIFF(CURDATE(), il.issue_date) AS days_passed FROM IssueLogs il JOIN Students s ON il.student_id = s.student_id JOIN Books b ON il.book_id = b.book_id WHERE il.return_date IS NULL AND DATEDIFF(CURDATE(), il.issue_date) > 14",
            "OverdueReport.csv"
        );

        exportQueryToCSV(
            "SELECT * FROM Books",
            "BooksInventory.csv"
        );

        exportQueryToCSV(
            "SELECT s.student_id, s.name, COUNT(il.issue_id) AS total_issued FROM Students s LEFT JOIN IssueLogs il ON s.student_id = il.student_id GROUP BY s.student_id, s.name ORDER BY total_issued DESC",
            "BooksPerStudent.csv"
        );
    }

    // ---------------- Main Menu ----------------
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("==== Library Management System ====");
        System.out.println("1. Add Book");
        System.out.println("2. Return Book");
        System.out.println("3. Delete Book");
        System.out.println("4. Search Book");
        System.out.println("5. Issue Book");
        System.out.print("Enter choice: ");
        int choice = sc.nextInt();
        sc.nextLine();

        switch (choice) {
            case 1:
                System.out.print("Enter title: ");
                String title = sc.nextLine();
                System.out.print("Enter author: ");
                String author = sc.nextLine();
                System.out.print("Total copies: ");
                int total = sc.nextInt();
                System.out.print("Available copies: ");
                int available = sc.nextInt();
                addBook(title, author, total, available);
                break;

            case 2:
                System.out.print("Enter issue ID: ");
                int issueId = sc.nextInt();
                sc.nextLine();
                System.out.print("Enter return date (YYYY-MM-DD): ");
                String returnDate = sc.nextLine();
                returnBook(issueId, returnDate);
                break;

            case 3:
                System.out.print("Enter book ID to delete: ");
                int bookId = sc.nextInt();
                deleteBook(bookId);
                break;

            case 4:
                System.out.print("Enter keyword to search: ");
                String keyword = sc.nextLine();
                searchBook(keyword);
                break;

            case 5:
                System.out.print("Enter book ID: ");
                int bId = sc.nextInt();
                System.out.print("Enter student ID: ");
                int sId = sc.nextInt();
                sc.nextLine();
                System.out.print("Enter issue date (YYYY-MM-DD): ");
                String iDate = sc.nextLine();
                issueBook(bId, sId, iDate);
                break;

            default:
                System.out.println("❌ Invalid choice.");
        }

        sc.close();
    }
}


