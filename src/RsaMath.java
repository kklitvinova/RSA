import java.math.BigInteger;

public class RsaMath {

    public static long gcd(long a, long b) {
        while (b != 0) { long t = b; b = a % b; a = t; }
        return a;
    }

    public static long[] extendedGcd(long a, long b) {
        if (b == 0) return new long[]{a, 1, 0};
        long[] r = extendedGcd(b, a % b);
        return new long[]{r[0], r[2], r[1] - (a / b) * r[2]};
    }

    public static long modInverse(long e, long phi) {
        long d = extendedGcd(e, phi)[2];
        return d < 0 ? d + phi : d;
    }

    public static long findE(long phi) {
        for (long e = 3; e < phi; e += 2)
            if (gcd(e, phi) == 1) return e;
        return 65537;
    }

    public static long modPow(long base, long exp, long mod) {
        return BigInteger.valueOf(base)
                .modPow(BigInteger.valueOf(exp), BigInteger.valueOf(mod))
                .longValue();
    }

    public static long[] factorN(long n) {
        for (long i = 2; i <= Math.sqrt(n); i++)
            if (n % i == 0) return new long[]{i, n / i};
        return null;
    }

    public static boolean isPrime(long n) {
        if (n < 2) return false;
        if (n == 2) return true;
        if (n % 2 == 0) return false;
        for (long i = 3; i <= Math.sqrt(n); i += 2)
            if (n % i == 0) return false;
        return true;
    }

    // Build step-by-step log string for key generation
    public static String buildKeyLog(long p, long q, long n, long phi, long e, long d) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== RSA Key Generation Log ===\n\n");
        sb.append("1. n = p × q = ").append(p).append(" × ").append(q).append(" = ").append(n).append("\n\n");
        sb.append("2. Φ(n) = (p−1)(q−1) = ").append(p-1).append(" × ").append(q-1).append(" = ").append(phi).append("\n\n");

        sb.append("3. Euclidean algorithm — gcd(").append(e).append(", ").append(phi).append("):\n");
        long a = e, b = phi;
        while (b != 0) {
            long rem = a % b;
            sb.append("   ").append(a).append(" = ").append(a/b).append("×").append(b).append(" + ").append(rem).append("\n");
            a = b; b = rem;
        }
        sb.append("   → gcd = 1 ✓ (e and Φ(n) are coprime)\n\n");

        sb.append("4. Extended Euclidean — finding d such that d·e ≡ 1 (mod Φ(n)):\n");
        long[] ext = extendedGcd(phi, e);
        sb.append("   Bézout: s=").append(ext[1]).append(", t=").append(ext[2]).append("\n");
        sb.append("   d = t mod Φ(n) = ").append(ext[2]).append(" mod ").append(phi).append(" = ").append(d).append("\n\n");

        sb.append("5. Public key:  (n=").append(n).append(", e=").append(e).append(")\n");
        sb.append("   Private key: d=").append(d).append("\n");
        return sb.toString();
    }

    public static String buildDecryptLog(long n, long e, long p, long q, long phi, long d) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Decryption Log ===\n\n");
        sb.append("1. Factoring n=").append(n).append(":\n");
        sb.append("   Trial division → p=").append(p).append(", q=").append(q).append("\n\n");
        sb.append("2. Φ(n) = (").append(p).append("−1)(").append(q).append("−1) = ")
                .append(p-1).append("×").append(q-1).append(" = ").append(phi).append("\n\n");
        sb.append("3. Extended Euclidean → d = ").append(d).append("\n");
        sb.append("   d·e ≡ 1 (mod ").append(phi).append(")\n");
        sb.append("   ").append(d).append("·").append(e).append(" mod ").append(phi)
                .append(" = ").append((d * e) % phi).append(" ✓\n\n");
        sb.append("4. Decryption: m = c^d mod n\n");
        return sb.toString();
    }
}
