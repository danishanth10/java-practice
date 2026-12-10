import java.util.*;


public class Task1Glasses {

    static final Set<Integer> ALLOWED = new HashSet<>(Arrays.asList(100, 110, 120, 130, 2070, 2080, 2090));
    static final int EXPECTED_COUNT = 200;


    static class GlassInputException extends Exception {
        GlassInputException(String msg) { super(msg); }
    }


    static int[] mergeSortDesc(int[] a) {
        if (a.length <= 1) return a.clone();
        int mid = a.length / 2;
        int[] left = mergeSortDesc(Arrays.copyOfRange(a, 0, mid));
        int[] right = mergeSortDesc(Arrays.copyOfRange(a, mid, a.length));
        return mergeDesc(left, right);
    }

    private static int[] mergeDesc(int[] l, int[] r) {
        int[] out = new int[l.length + r.length];
        int i = 0, j = 0, k = 0;
        while (i < l.length && j < r.length) {
            if (l[i] >= r[j]) out[k++] = l[i++];
            else              out[k++] = r[j++];
        }
        while (i < l.length) out[k++] = l[i++];
        while (j < r.length) out[k++] = r[j++];
        return out;
    }


    static void validate(int[] glasses, int expectedCount, Set<Integer> allowed) throws GlassInputException {
        if (glasses == null)
            throw new GlassInputException("Input is null - an array of glass volumes is required.");
        if (glasses.length == 0)
            throw new GlassInputException("Input is empty - there are no glasses to arrange.");
        if (expectedCount > 0 && glasses.length != expectedCount)
            throw new GlassInputException("Expected " + expectedCount + " glasses but received " + glasses.length + ".");
        for (int i = 0; i < glasses.length; i++) {
            if (glasses[i] <= 0)
                throw new GlassInputException("Glass #" + (i + 1) + " has an invalid volume (" + glasses[i] + " ml). Must be > 0.");
            if (allowed != null && !allowed.contains(glasses[i]))
                throw new GlassInputException("Glass #" + (i + 1) + " has volume " + glasses[i] + " ml which is not an allowed size.");
        }
    }

    static int[] parse(String[] tokens) throws GlassInputException {
        if (tokens == null) throw new GlassInputException("Input is null.");
        int[] r = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try { r[i] = Integer.parseInt(tokens[i].trim()); }
            catch (NumberFormatException e) {
                throw new GlassInputException("Glass #" + (i + 1) + " has a non-numeric volume: '" + tokens[i] + "'.");
            }
        }
        return r;
    }


    /** Equal sizes cannot go inside each other, so nest k takes the k-th glass of every size. */
    static List<List<Integer>> buildNests(int[] sortedDesc) {
        TreeMap<Integer, Integer> counts = new TreeMap<>(Comparator.reverseOrder());
        for (int v : sortedDesc) counts.merge(v, 1, Integer::sum);
        int maxCount = Collections.max(counts.values());
        List<List<Integer>> nests = new ArrayList<>();
        for (int k = 0; k < maxCount; k++) {
            List<Integer> nest = new ArrayList<>();
            for (Map.Entry<Integer, Integer> e : counts.entrySet())
                if (e.getValue() > k) nest.add(e.getKey());
            nests.add(nest);
        }
        return nests;
    }

    static int[] generateRandom(int n, long seed) {
        Integer[] sizes = ALLOWED.stream().sorted().toArray(Integer[]::new);
        Random rnd = new Random(seed);
        int[] g = new int[n];
        for (int i = 0; i < n; i++) g[i] = sizes[rnd.nextInt(sizes.length)];
        return g;
    }

    static boolean isDescending(int[] a) {
        for (int i = 0; i + 1 < a.length; i++) if (a[i] < a[i + 1]) return false;
        return true;
    }


    // ---------------------------------------------------------- Error handling demo
    static void testCase(String title, int[] data) {
        System.out.println("Test: " + title);
        try {
            validate(data, EXPECTED_COUNT, ALLOWED);
            System.out.println("  -> Valid input, sorted OK\n");
        } catch (GlassInputException e) {
            System.out.println("  -> ERROR caught: " + e.getMessage() + "\n");
        }
    }

    static void demoErrorHandling() {
        System.out.println("ERROR HANDLING DEMO \n");

        testCase("Empty array", new int[0]);
        testCase("null input", null);

        int[] few = new int[199];
        Arrays.fill(few, 100);
        testCase("Only 199 glasses", few);

        int[] negative = new int[200];
        Arrays.fill(negative, 100);
        negative[199] = -110;
        testCase("Negative volume (-110)", negative);

        int[] zero = new int[200];
        Arrays.fill(zero, 100);
        zero[199] = 0;
        testCase("Zero volume", zero);

        int[] wrongSize = new int[200];
        Arrays.fill(wrongSize, 100);
        wrongSize[199] = 500;
        testCase("Size not allowed (500 ml)", wrongSize);

        System.out.println("Test: Text value 'abc' in input");
        try {
            parse(new String[]{"100", "abc"});
        } catch (GlassInputException e) {
            System.out.println("  -> ERROR caught: " + e.getMessage() + "\n");
        }
    }




    public static void main(String[] args) {
        demoErrorHandling();
        int[] glasses = generateRandom(EXPECTED_COUNT, 2107);
        System.out.println("First 15 glasses on the floor (unsorted): " + Arrays.toString(Arrays.copyOf(glasses, 15)));
        try {
            validate(glasses, EXPECTED_COUNT, ALLOWED);
            int[] sorted = mergeSortDesc(glasses);
            List<List<Integer>> nests = buildNests(sorted);

            System.out.println("\nFirst 15 after merge sort (descending): " + Arrays.toString(Arrays.copyOf(sorted, 15)));
            System.out.println("Last 15 after merge sort (descending):  " + Arrays.toString(Arrays.copyOfRange(sorted, 185, 200)));

            Map<Integer, Integer> counts = new TreeMap<>(Comparator.reverseOrder());
            for (int v : sorted) counts.merge(v, 1, Integer::sum);
            System.out.println("\nCount of each size: " + counts);
            System.out.println("Number of nested stacks needed: " + nests.size());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < nests.get(0).size(); i++) sb.append(i > 0 ? " > " : "").append(nests.get(0).get(i)).append(" ml");
            System.out.println("Stack 1 (outermost -> innermost): " + sb);
            System.out.println("Sorted correctly: " + isDescending(sorted));
        } catch (GlassInputException e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }
}
