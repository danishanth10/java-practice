import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;


public class Task2Library {

    static final BigDecimal STANDARD_RATE = new BigDecimal("0.50");
    static final BigDecimal SEVERE_RATE   = new BigDecimal("1.50");
    static final int SEVERE_AFTER_DAY     = 14;
    static final BigDecimal FINE_CAP      = new BigDecimal("25.00");
    static final String GOOD = "Good Standing", WARNING = "Warning", SUSPENDED = "Suspended";
    static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    static class LibraryException extends Exception {
        LibraryException(String msg) { super(msg); }
    }

    static class Book {
        final String title; final int daysOverdue;
        Book(String title, int daysOverdue) { this.title = title; this.daysOverdue = daysOverdue; }
    }

    static class Member {
        final String id, name, email; final List<Book> books = new ArrayList<>();
        Member(String id, String name, String email) { this.id = id; this.name = name; this.email = email; }
    }

    static class FineLine {
        final String title; final int days; final BigDecimal fine; final boolean capped;
        FineLine(String t, int d, BigDecimal f, boolean c) { title = t; days = d; fine = f; capped = c; }
    }

    static class Result {
        Member member; List<FineLine> lines = new ArrayList<>();
        BigDecimal total; String status; boolean membershipCancelled; String email; String emailFile;
    }


    static void validateDays(int days) throws LibraryException {
        if (days < 0) throw new LibraryException("Days overdue cannot be negative (" + days + ").");
    }

    static int parseDays(String text) throws LibraryException {
        try { int d = Integer.parseInt(text.trim()); validateDays(d); return d; }
        catch (NumberFormatException e) { throw new LibraryException("Days overdue must be a whole number, got '" + text + "'."); }
    }

    static void validateMember(Member m) throws LibraryException {
        if (m == null) throw new LibraryException("Member object is required.");
        if (m.id == null || m.id.trim().isEmpty()) throw new LibraryException("Member ID cannot be empty.");
        if (m.name == null || m.name.trim().isEmpty()) throw new LibraryException("Member name cannot be empty.");
        if (m.email == null || !EMAIL.matcher(m.email).matches()) throw new LibraryException("Invalid e-mail address: '" + m.email + "'.");
        for (Book b : m.books) {
            if (b.title == null || b.title.trim().isEmpty()) throw new LibraryException("Every book needs a title.");
            validateDays(b.daysOverdue);
        }
    }


    static BigDecimal money(BigDecimal x) { return x.setScale(2, RoundingMode.HALF_UP); }


    static BigDecimal rawFine(int days) throws LibraryException {
        validateDays(days);
        BigDecimal raw;
        if (days <= SEVERE_AFTER_DAY) raw = STANDARD_RATE.multiply(BigDecimal.valueOf(days));
        else raw = STANDARD_RATE.multiply(BigDecimal.valueOf(SEVERE_AFTER_DAY))
                .add(SEVERE_RATE.multiply(BigDecimal.valueOf(days - SEVERE_AFTER_DAY)));
        return money(raw);
    }


    static BigDecimal bookFine(int days) throws LibraryException {
        BigDecimal raw = rawFine(days);
        return raw.compareTo(FINE_CAP) > 0 ? FINE_CAP : raw;
    }

    static boolean capExceeded(int days) throws LibraryException {
        return rawFine(days).compareTo(FINE_CAP) > 0;
    }

    static String determineStatus(BigDecimal total, boolean anyCapExceeded) {
        if (anyCapExceeded || total.compareTo(FINE_CAP) > 0) return SUSPENDED;
        if (total.signum() == 0) return GOOD;
        return WARNING;
    }

    static String buildEmail(Member m, BigDecimal total, List<FineLine> lines) {
        StringBuilder sb = new StringBuilder();
        sb.append("To: ").append(m.email).append("\n")
                .append("From: library@university.example\n")
                .append("Subject: Library membership cancelled - overdue fines\n\n")
                .append("Dear ").append(m.name).append(",\n\n")
                .append("Your library membership (ID ").append(m.id).append(") has been CANCELLED because the fine for\n")
                .append("at least one overdue book exceeded the maximum of USD ").append(FINE_CAP).append(".\n\n")
                .append("Overdue items:\n");
        for (FineLine l : lines)
            sb.append("  - ").append(l.title).append(": ").append(l.days).append(" days overdue, fine USD ")
                    .append(l.fine).append(l.capped ? " (cap reached)" : "").append("\n");
        sb.append("\nTotal fine payable: USD ").append(total).append("\n")
                .append("Please visit the library counter to settle the fine and re-apply for membership.\n\n")
                .append("University Library");
        return sb.toString();
    }


    static String sendEmail(String text, Member m, String outbox) throws LibraryException {
        try {
            Path dir = Paths.get(outbox);
            Files.createDirectories(dir);
            Path file = dir.resolve("suspension_" + m.id + ".txt");
            Files.write(file, text.getBytes(StandardCharsets.UTF_8));
            return file.toString();
        } catch (java.io.IOException e) {
            throw new LibraryException("Could not send e-mail: " + e.getMessage());
        }
    }

    static Result processMember(Member m, boolean sendMail, String outbox) throws LibraryException {
        validateMember(m);
        Result r = new Result();
        r.member = m;
        BigDecimal total = BigDecimal.ZERO;
        boolean anyCap = false;
        for (Book b : m.books) {
            boolean capped = capExceeded(b.daysOverdue);
            BigDecimal fine = bookFine(b.daysOverdue);
            r.lines.add(new FineLine(b.title, b.daysOverdue, fine, capped));
            total = total.add(fine);
            anyCap |= capped;
        }
        r.total = money(total);
        r.status = determineStatus(r.total, anyCap);
        r.membershipCancelled = r.status.equals(SUSPENDED);
        if (r.membershipCancelled) {
            r.email = buildEmail(m, r.total, r.lines);
            if (sendMail) r.emailFile = sendEmail(r.email, m, outbox);
        }
        return r;
    }

    static void printReport(Result r) {
        String line = "=".repeat(62), dash = "-".repeat(62);
        System.out.println(line);
        System.out.println(" Member : " + r.member.name + " (" + r.member.id + ")   E-mail: " + r.member.email);
        System.out.println(dash);
        System.out.printf(" %-28s%6s%14s  %s%n", "Book", "Days", "Fine (USD)", "Cap");
        for (FineLine l : r.lines)
            System.out.printf(" %-28s%6d%14s  %s%n", l.title, l.days, l.fine, l.capped ? "YES" : "-");
        System.out.println(dash);
        System.out.println(" TOTAL FINE     : USD " + r.total);
        System.out.println(" ACCOUNT STATUS : " + r.status);
        if (r.membershipCancelled) {
            System.out.println(" MEMBERSHIP     : CANCELLED");
            if (r.emailFile != null) System.out.println(" E-MAIL         : generated and sent -> " + r.emailFile);
        }
        System.out.println(line);
    }


    static void interactive() {
        Scanner in = new Scanner(System.in);
        System.out.println("\nUniversity Library : Overdue Fine System ");
        Member m;
        while (true) {
            System.out.print("Member ID: ");     String id = in.nextLine().trim();
            System.out.print("Member name: ");   String name = in.nextLine().trim();
            System.out.print("Member e-mail: "); String email = in.nextLine().trim();
            m = new Member(id, name, email);
            try { validateMember(m); break; }
            catch (LibraryException e) { System.out.println("  Error: " + e.getMessage()); }
        }
        while (true) {
            System.out.print("Overdue book title (blank to finish): ");
            String title = in.nextLine().trim();
            if (title.isEmpty()) break;
            while (true) {
                System.out.print("  Days overdue: ");
                try { m.books.add(new Book(title, parseDays(in.nextLine()))); break; }
                catch (LibraryException e) { System.out.println("  Invalid input - " + e.getMessage()); }
            }
        }
        try { printReport(processMember(m, true, "outbox")); }
        catch (LibraryException e) { System.out.println("Error: " + e.getMessage()); }
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("demo")) {
            try {
                Member a = new Member("M101", "Nimal Silva", "nimal@cinec.edu");
                Member b = new Member("M102", "Kavya Raj", "kavya@cinec.edu");
                b.books.add(new Book("Data Structures", 5)); b.books.add(new Book("Algorithms", 10));
                Member c = new Member("M103", "Amal Perera", "amal@cinec.edu");
                c.books.add(new Book("Database Systems", 20)); c.books.add(new Book("Operating Systems", 40));
                for (Member m : new Member[]{a, b, c}) {
                    Result r = processMember(m, true, "outbox");
                    printReport(r);
                    if (r.email != null) System.out.println("\n GENERATED E-MAIL \n" + r.email + "\n");
                }
            } catch (LibraryException e) { System.out.println("Error: " + e.getMessage()); }
        } else interactive();
    }
}
