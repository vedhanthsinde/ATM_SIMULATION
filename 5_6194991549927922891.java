import java.util.Scanner;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.io.*;

/**
 * AtmSimulation1_PersistentReports.java
 * ATM simulation with report persistence (reports saved to reports.csv).
 *
 * Features:
 * - Full menu including options 7 (report) and 8 (view reports)
 * - Robust input reading (safeReadLine, readInt, readDouble)
 * - Persist reports to REPORT_FILE and load at startup
 * - Simple CSV escaping for commas in descriptions
 */
public class AtmSimulation1_PersistentReports {

    // --- Sample account data stored in parallel arrays (simple beginner approach) ---
    static String[] accountNumbers = { "1001", "1002", "1003" };
    static String[] accountPins    = { "1111", "2222", "3333" };
    static double[] accountBal     = { 1500.00, 780.50, 3200.00 };

    // For recording last 5 transactions in current session (positive = deposit, negative = withdraw)
    static double[] lastTx = new double[5];
    static int txIndex = 0;

    // For storing problem reports (simple arrays, capacity 50)
    static String[] reportIds = new String[50];
    static String[] reportAcc = new String[50];
    static String[] reportDesc = new String[50];
    static String[] reportTime = new String[50];
    static String[] reportStatus = new String[50]; // e.g., "Open", "Resolved"
    static int reportCount = 0;

    // Scanner (single instance for input)
    static Scanner sc = new Scanner(System.in);

    // Date formatter
    static DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // File where reports are persisted
    static final String REPORT_FILE = "reports.csv";

    public static void main(String[] args) {
        // Load existing reports from file (if any)
        loadReportsFromFile();

        // Top-level try/catch to handle unexpected runtime exceptions gracefully.
        try {
            System.out.println("=== SIMPLE ATM (Final) ===");
            System.out.println("Available accounts: 1001, 1002, 1003 (use these to login)");

            // Ask for account number
            System.out.print("Enter your account number: ");
            System.out.flush();
            String accNo = safeReadLine();
            if (accNo == null) {
                System.out.println("No input available. Exiting.");
                return;
            }
            accNo = accNo.trim();

            // Use recursive search to find the account index
            int idx = recursiveSearch(accountNumbers, accNo, 0);
            if (idx == -1) {
                System.out.println("Account not found. Exiting.");
                return;
            }

            // PIN verification (simple, beginner-level)
            System.out.print("Enter PIN: ");
            System.out.flush();
            String enteredPin = safeReadLine();
            if (enteredPin == null) {
                System.out.println("No input available. Exiting.");
                return;
            }
            enteredPin = enteredPin.trim();

            if (!enteredPin.equals(accountPins[idx])) {
                System.out.println("Incorrect PIN. Access denied.");
                return;
            }

            System.out.println("Login successful. Welcome!");
            boolean sessionActive = true;

            // Menu loop
            while (sessionActive) {
                showMenu();
                int choice = readInt();

                if (choice == 1) {
                    // Balance Inquiry
                    System.out.println("Current Balance: " + format(accountBal[idx]));
                } else if (choice == 2) {
                    // Withdrawal
                    System.out.print("Enter amount to withdraw: ");
                    System.out.flush();
                    double amt = readDouble();
                    if (amt <= 0) {
                        System.out.println("Invalid amount!");
                    } else if (amt > accountBal[idx]) {
                        System.out.println("Insufficient funds!");
                    } else {
                        accountBal[idx] -= amt;
                        recordTransaction(-amt);
                        System.out.println("Withdrawal successful. New balance: " + format(accountBal[idx]));
                    }
                } else if (choice == 3) {
                    // Deposit
                    System.out.print("Enter amount to deposit: ");
                    System.out.flush();
                    double amt = readDouble();
                    if (amt <= 0) {
                        System.out.println("Invalid amount!");
                    } else {
                        accountBal[idx] += amt;
                        recordTransaction(+amt);
                        System.out.println("Deposit successful. New balance: " + format(accountBal[idx]));
                    }
                } else if (choice == 4) {
                    // Show last transactions (array demo)
                    System.out.println("--- Last transactions (most recent first) ---");
                    printLastTransactions();
                } else if (choice == 5) {
                    // Demonstrate recursive search again (educational)
                    System.out.print("Enter account number to search using recursion: ");
                    System.out.flush();
                    String key = safeReadLine();
                    if (key == null) {
                        System.out.println("No input. Returning to menu.");
                    } else {
                        key = key.trim();
                        int found = recursiveSearch(accountNumbers, key, 0);
                        if (found >= 0) System.out.println("Account " + key + " found at index " + found);
                        else System.out.println("Account " + key + " not found.");
                    }
                } else if (choice == 6) {
                    // Exit
                    sessionActive = false;
                    System.out.println("Thank you! Session ended.");
                } else if (choice == 7) {
                    // Report a problem
                    System.out.println("--- Report a Problem ---");
                    System.out.print("Please describe the issue you are experiencing with our banking services : ");
                    System.out.flush();
                    String desc = safeReadLine(); 
                    if (desc == null || desc.trim().isEmpty()) {
                        System.out.println("No description entered. Returning to menu.");
                    } else {
                        String ticketId = generateTicketId();
                        String timeStamp = LocalDateTime.now().format(dtf);
                        // Save report with the current account number accNo
                        saveReport(ticketId, accNo, desc.trim(), timeStamp);
                        // persist immediately
                        appendReportToFile(ticketId, accNo, desc.trim(), timeStamp, "Open");
                        System.out.println("Thank you. Your problem has been reported.");
                        System.out.println("Ticket ID: " + ticketId);
                        System.out.println("Our team will resolve the issue within 24 hours.");
                    }
                } else if (choice == 8) {
                    // View my reports
                    System.out.println("--- My Reported Problems ---");
                    boolean any = false;
                    for (int i = 0; i < reportCount; i++) {
                        String rAcc = reportAcc[i];
                        if (rAcc != null && rAcc.equals(accNo)) {
                            any = true;
                            System.out.println("Ticket: " + nonNull(reportIds[i]));
                            System.out.println(" Time: " + nonNull(reportTime[i]));
                            System.out.println(" Desc: " + nonNull(reportDesc[i]));
                            System.out.println(" Status: " + nonNull(reportStatus[i]));
                            System.out.println("-----------------------------");
                        }
                    }
                    if (!any) System.out.println("You have no reported problems.");
                } else {
                    System.out.println("Invalid choice. Try again.");
                }
            }
        } catch (Exception e) {
            System.out.println("An unexpected error occurred: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Close Scanner safely if it's still open
            try {
                if (sc != null) sc.close();
            } catch (Exception e) {
                // ignore
            }
        }
    }

    // -------------------------
    // File persistence helpers
    // -------------------------

    // Load reports from REPORT_FILE into memory arrays (up to capacity)
    static void loadReportsFromFile() {
        File f = new File(REPORT_FILE);
        if (!f.exists()) return;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null && reportCount < reportIds.length) {
                // CSV format: ticketId,accNo,desc,time,status
                String[] parts = splitCsvLine(line);
                if (parts.length >= 5) {
                    reportIds[reportCount] = parts[0];
                    reportAcc[reportCount] = parts[1];
                    reportDesc[reportCount] = unescape(parts[2]);
                    reportTime[reportCount] = parts[3];
                    reportStatus[reportCount] = parts[4];
                    reportCount++;
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: failed to load reports from file: " + e.getMessage());
        }
    }

    // Append a saved report to the CSV file
    static void appendReportToFile(String ticketId, String accNo, String desc, String timeStamp, String status) {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(REPORT_FILE, true))) {
            String safeDesc = escape(desc);
            String line = String.join(",", ticketId, accNo, safeDesc, timeStamp, status);
            bw.write(line);
            bw.newLine();
            bw.flush();
        } catch (IOException e) {
            System.out.println("Warning: failed to write report to file: " + e.getMessage());
        }
    }

    // Basic CSV escaping (we avoid quotes for simplicity)
    static String escape(String s) {
        if (s == null) return "";
        return s.replace("\n", " ").replace("\r", " ").replace(",", "&#44;");
    }

    static String unescape(String s) {
        if (s == null) return "";
        return s.replace("&#44;", ",");
    }

    // Split a CSV line that uses our simple escaping
    static String[] splitCsvLine(String line) {
        return line.split(",", -1);
    }

    // -------------------------
    // Helper / Utility Methods
    // -------------------------

    // Print menu (robust)
    static void showMenu() {
        System.out.println();
        System.out.println("----- ATM MENU -----");
        System.out.println("1. Balance Inquiry");
        System.out.println("2. Withdraw Money");
        System.out.println("3. Deposit Money");
        System.out.println("4. Show Last Transactions (array demo)");
        System.out.println("5. Recursive Search Demo (accounts)");
        System.out.println("6. Exit");
        System.out.println("7. Report a Problem (Report ATM issue, get ticket)");
        System.out.println("8. View My Reports");
        System.out.print("Enter your choice: ");
        System.out.flush(); // ensure menu text appears immediately
    }

    // Read integer safely
    static int readInt() {
        while (true) {
            try {
                String s = safeReadLine();
                if (s == null) {
                    System.out.println("\nInput closed. Exiting menu with default choice 6.");
                    return 6; // default to Exit if input closed
                }
                s = s.trim();
                if (s.isEmpty()) {
                    System.out.print("Please enter a choice (1-8): ");
                    continue;
                }
                int val = Integer.parseInt(s);
                return val;
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid integer (1-8): ");
            } catch (Exception e) {
                System.out.println("Input error: " + e.getMessage());
                return 6; // safe fallback to exit
            }
        }
    }

    // Read double safely
    static double readDouble() {
        while (true) {
            try {
                String s = safeReadLine();
                if (s == null) {
                    System.out.println("Input closed. Returning 0.0.");
                    return 0.0;
                }
                s = s.trim();
                if (s.isEmpty()) {
                    System.out.print("Please enter a valid number: ");
                    continue;
                }
                return Double.parseDouble(s);
            } catch (NumberFormatException e) {
                System.out.print("Please enter a valid number: ");
            } catch (Exception e) {
                System.out.println("Input error: " + e.getMessage());
                return 0.0;
            }
        }
    }

    // Format currency-like output
    static String format(double v) {
        return String.format("%.2f", v);
    }

    // Record transaction into a circular array (lastTx)
    static void recordTransaction(double amt) {
        lastTx[txIndex] = amt;
        txIndex = (txIndex + 1) % lastTx.length; // circular index
    }

    // Print last transactions (most recent first)
    static void printLastTransactions() {
        boolean any = false;
        for (int i = 0; i < lastTx.length; i++) {
            int pos = (txIndex - 1 - i);
            if (pos < 0) pos += lastTx.length;
            double val = lastTx[pos];
            if (val != 0.0) {
                any = true;
                if (val < 0) {
                    System.out.println("Withdraw: " + format(-val));
                } else {
                    System.out.println("Deposit: " + format(val));
                }
            }
        }
        if (!any) System.out.println("No transactions recorded yet.");
    }

    /**
     * Recursive linear search:
     * returns index of key in array arr starting from idx, or -1 if not found.
     */
    static int recursiveSearch(String[] arr, String key, int idx) {
        if (idx >= arr.length) return -1;        // base case: not found
        if (arr[idx].equals(key)) return idx;   // found
        return recursiveSearch(arr, key, idx + 1); // recursive step
    }

    // -------------------------
    // Reporting helper methods
    // -------------------------
    static synchronized String generateTicketId() {
        // Use reportCount+1 so IDs increase even for loaded reports
        String timePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "T" + timePart + "_" + String.format("%03d", reportCount + 1);
    }

    static void saveReport(String ticketId, String accNo, String desc, String timeStamp) {
        if (reportCount >= reportIds.length) {
            System.out.println("Report storage full. Please contact bank support directly.");
            return;
        }
        reportIds[reportCount] = ticketId;
        reportAcc[reportCount] = accNo;
        reportDesc[reportCount] = desc;
        reportTime[reportCount] = timeStamp;
        reportStatus[reportCount] = "Open";
        reportCount++;
    }

    // Helper: safe read a line or return null if closed
    static String safeReadLine() {
        try {
            if (sc == null) return null;
            // direct nextLine with exception handling is more robust in some consoles
            return sc.nextLine();
        } catch (java.util.NoSuchElementException | IllegalStateException e) {
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    // Helper: return non-null string for printing
    static String nonNull(String s) {
        return (s == null) ? "" : s;
    }
}
