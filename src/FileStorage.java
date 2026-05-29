import java.io.*;

public class FileStorage {

    public static void save(String path, long n, long e, long[] cipher) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(path))) {
            pw.println("n=" + n);
            pw.println("e=" + e);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < cipher.length; i++) {
                if (i > 0) sb.append(" ");
                sb.append(cipher[i]);
            }
            pw.println("cipher=" + sb);
        }
    }

    // Returns [n, e] and cipher as parallel arrays packed into a record-like array
    public static LoadedData load(String path) throws IOException {
        long n = 0, e = 0;
        long[] cipher = null;
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("n=")) n = Long.parseLong(line.substring(2).trim());
                else if (line.startsWith("e=")) e = Long.parseLong(line.substring(2).trim());
                else if (line.startsWith("cipher=")) {
                    String[] parts = line.substring(7).trim().split(" ");
                    cipher = new long[parts.length];
                    for (int i = 0; i < parts.length; i++)
                        cipher[i] = Long.parseLong(parts[i]);
                }
            }
        }
        return new LoadedData(n, e, cipher);
    }

    public record LoadedData(long n, long e, long[] cipher) {}
}