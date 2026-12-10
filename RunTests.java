import java.util.*;

/** Test runner for both tasks.  Run: java RunTests */
public class RunTests {
    static int pass = 0, fail = 0;

    static void check(String id, String desc, String expected, String actual) {
        boolean ok = expected.equals(actual);
        if (ok) pass++; else fail++;
        System.out.printf("%-5s%-50s%-7s%s%n", id, desc, ok ? "PASS" : "FAIL",
                ok ? actual : "expected [" + expected + "] got [" + actual + "]");
    }

    interface Thrower { void run() throws Exception; }

    static String err(Thrower t) {
        try { t.run(); return "No error"; } catch (Exception e) { return e.getClass().getSimpleName() + ": " + e.getMessage(); }
    }

    static int[] filled(int n, int v) { int[] a = new int[n]; Arrays.fill(a, v); return a; }

    static int[] with(int[] a, int v) { int[] b = a.clone(); b[b.length - 1] = v; return b; }

    static String fine(int d) { try { return Task2Library.bookFine(d).toString(); } catch (Exception e) { return e.getMessage(); } }

    static Task2Library.Member mem(String email, int... days) {
        Task2Library.Member m = new Task2Library.Member("M001", "Amal Perera", email);
        for (int i = 0; i < days.length; i++) m.books.add(new Task2Library.Book("Book " + (i + 1), days[i]));
        return m;
    }
    static String run(Task2Library.Member m) {
        try { Task2Library.Result r = Task2Library.processMember(m, false, "test_outbox");
            return r.total + " | " + r.status + " | cancelled=" + r.membershipCancelled; }
        catch (Exception e) { return e.getMessage(); }
    }

    public static void main(String[] args) {

        System.out.println("TASK 1 : glasses");

        int[] g = Task1Glasses.generateRandom(200, 1);
        int[] s = Task1Glasses.mergeSortDesc(g);
        int[] ref = g.clone(); Arrays.sort(ref);
        int[] refDesc = new int[200]; for (int i = 0; i < 200; i++) refDesc[i] = ref[199 - i];
        check("T1", "200 random glasses sorted descending", "true", String.valueOf(Arrays.equals(s, refDesc)));

        check("T2", "First is 2090, last is 100", "2090,100", s[0] + "," + s[199]);

        check("T3", "All equal (2090) -> 200 stacks of 1", "200",
                String.valueOf(Task1Glasses.buildNests(filled(200, 2090)).size()));
        int[] asc = ref;
        check("T4", "Ascending input reversed", "true", String.valueOf(Arrays.equals(Task1Glasses.mergeSortDesc(asc), refDesc)));

        check("T5", "Already descending unchanged", "true", String.valueOf(Arrays.equals(Task1Glasses.mergeSortDesc(refDesc), refDesc)));

        check("T6", "merge sort [3,1,2]", "[3, 2, 1]", Arrays.toString(Task1Glasses.mergeSortDesc(new int[]{3, 1, 2})));

        check("T7", "single / empty array", "[5]|[]",
                Arrays.toString(Task1Glasses.mergeSortDesc(new int[]{5})) + "|" + Arrays.toString(Task1Glasses.mergeSortDesc(new int[]{})));
        List<List<Integer>> nests = Task1Glasses.buildNests(s);
        boolean strict = true; int tot = 0;
        for (List<Integer> n : nests) { tot += n.size(); for (int i = 0; i + 1 < n.size(); i++) if (n.get(i) <= n.get(i + 1)) strict = false; }
        check("T8", "Every nest strictly decreasing, total 200", "true,200", strict + "," + tot);

        Set<Integer> A = Task1Glasses.ALLOWED;
        check("E1", "Empty array", "GlassInputException: Input is empty - there are no glasses to arrange.",
                err(() -> Task1Glasses.validate(new int[0], 200, A)));

        check("E2", "null input", "GlassInputException: Input is null - an array of glass volumes is required.",
                err(() -> Task1Glasses.validate(null, 200, A)));

        check("E3", "Only 199 glasses", "GlassInputException: Expected 200 glasses but received 199.",
                err(() -> Task1Glasses.validate(filled(199, 100), 200, A)));

        check("E4", "201 glasses", "GlassInputException: Expected 200 glasses but received 201.",
                err(() -> Task1Glasses.validate(filled(201, 100), 200, A)));

        check("E5", "Text value 'abc'", "GlassInputException: Glass #2 has a non-numeric volume: 'abc'.",
                err(() -> Task1Glasses.parse(new String[]{"100", "abc"})));


        check("E6", "Negative volume (-110)", "GlassInputException: Glass #200 has an invalid volume (-110 ml). Must be > 0.",
                err(() -> Task1Glasses.validate(with(filled(200, 100), -110), 200, A)));

        check("E7", "Zero volume", "GlassInputException: Glass #200 has an invalid volume (0 ml). Must be > 0.",
                err(() -> Task1Glasses.validate(with(filled(200, 100), 0), 200, A)));

        check("E8", "Size not allowed (500 ml)", "GlassInputException: Glass #200 has volume 500 ml which is not an allowed size.",
                err(() -> Task1Glasses.validate(with(filled(200, 100), 500), 200, A)));





        System.out.println("\nTASK 2 : library");

        String[][] fines = {{"F1","0","0.00"},{"F2","1","0.50"},{"F3","10","5.00"},{"F4","14","7.00"},{"F5","15","8.50"},
                {"F6","20","16.00"},{"F7","26","25.00"},{"F8","27","25.00"},{"F9","365","25.00"}};

        for (String[] f : fines) check(f[0], f[1] + " days overdue -> fine", f[2], fine(Integer.parseInt(f[1])));

        check("F10", "Cap exceeded at 26 days", "false", err2(() -> String.valueOf(Task2Library.capExceeded(26))));

        check("F11", "Cap exceeded at 27 days", "true", err2(() -> String.valueOf(Task2Library.capExceeded(27))));

        String e = "amal@uni.lk";

        check("S1", "No overdue books", "0.00 | Good Standing | cancelled=false", run(mem(e)));

        check("S2", "Book with 0 days", "0.00 | Good Standing | cancelled=false", run(mem(e, 0)));

        check("S3", "1 day (0.50)", "0.50 | Warning | cancelled=false", run(mem(e, 1)));

        check("S4", "Total exactly 10.00 (10+10 days)", "10.00 | Warning | cancelled=false", run(mem(e, 10, 10)));


        check("S5", "Total 16.00", "16.00 | Warning | cancelled=false", run(mem(e, 20)));

        check("S6", "Total exactly 25.00 (26 days)", "25.00 | Warning | cancelled=false", run(mem(e, 26)));

        check("S7", "27 days (26.50 > 25)", "25.00 | Suspended | cancelled=true", run(mem(e, 27)));

        check("S8", "Two books 20+20 -> 32.00", "32.00 | Suspended | cancelled=true", run(mem(e, 20, 20)));

        check("S9", "100 days overdue", "25.00 | Suspended | cancelled=true", run(mem(e, 100)));

        check("S10", "5 days + 30 days", "27.50 | Suspended | cancelled=true", run(mem(e, 5, 30)));

        check("M1", "E-mail text addressed to member", "true",
                err2(() -> String.valueOf(Task2Library.processMember(mem(e, 40), false, "x").email.contains("To: amal@uni.lk"))));
        check("M2", "No e-mail for Warning member", "null",
                err2(() -> String.valueOf(Task2Library.processMember(mem(e, 5), false, "x").email)));
        check("M3", "E-mail file written to outbox", "true",
                err2(() -> { Task2Library.processMember(mem(e, 40), true, "test_outbox");
                    return String.valueOf(java.nio.file.Files.exists(java.nio.file.Paths.get("test_outbox/suspension_M001.txt"))); }));
        check("E9", "Negative days (-3)", "LibraryException: Days overdue cannot be negative (-3).", err(() -> Task2Library.bookFine(-3)));

        check("E10", "Text days 'ten'", "LibraryException: Days overdue must be a whole number, got 'ten'.", err(() -> Task2Library.parseDays("ten")));

        check("E11", "Decimal days '2.5'", "LibraryException: Days overdue must be a whole number, got '2.5'.", err(() -> Task2Library.parseDays("2.5")));

        check("E12", "Invalid e-mail", "LibraryException: Invalid e-mail address: 'amal@uni'.",
                err(() -> Task2Library.processMember(mem("amal@uni", 5), false, "x")));
        check("E13", "Empty member name", "LibraryException: Member name cannot be empty.",
                err(() -> Task2Library.processMember(new Task2Library.Member("M9", "", "a@b.lk"), false, "x")));
        check("E14", "Empty book title", "LibraryException: Every book needs a title.", err(() -> {
            Task2Library.Member m = new Task2Library.Member("M9", "Sam", "a@b.lk"); m.books.add(new Task2Library.Book("", 3));
            Task2Library.processMember(m, false, "x"); }));

        System.out.println("-".repeat(100));
        System.out.println("TOTAL: " + (pass + fail) + "   PASSED: " + pass + "   FAILED: " + fail);
    }

    interface Supplier2 { String get() throws Exception; }
    static String err2(Supplier2 s) { try { return s.get(); } catch (Exception e) { return e.getMessage(); } }
}
