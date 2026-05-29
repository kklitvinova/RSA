import java.io.*;
import java.util.Arrays;

public class FileStorage {

    // Save ciphertext and public key to file
    public static void save(String filename, long n, long e, long[] cipher) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename))) {
            pw.println("n=" + n);
            pw.println("e=" + e);
            // cipher as space-separated numbers
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cipher.length; i++) {
                if (i > 0) sb.append(" ");
                sb.append(cipher[i]);
            }
            pw.println("cipher=" + sb);
        }
        System.out.println("Saved to " + filename);
    }

    // Read ciphertext and public key from file
    public static long[][] load(String filename) throws IOException {
        long n = 0, e = 0;
        long[] cipher = null;

        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("n=")) n = Long.parseLong(line.substring(2));
                else if (line.startsWith("e=")) e = Long.parseLong(line.substring(2));
                else if (line.startsWith("cipher=")) {
                    String[] parts = line.substring(7).split(" ");
                    cipher = new long[parts.length];
                    for (int i = 0; i < parts.length; i++) cipher[i] = Long.parseLong(parts[i]);
                }
            }
        }

        System.out.println("Loaded from " + filename + ": n=" + n + ", e=" + e + ", " + (cipher != null ? cipher.length : 0) + " chars");
        return new long[][]{{n}, {e}, cipher};
    }
}