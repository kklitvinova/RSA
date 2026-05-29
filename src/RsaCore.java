public class RsaCore {
    public long n, e, d, p, q, phi;

    public void generateKeys(long p, long q) {
        this.p = p; this.q = q;
        this.n = p * q;
        this.phi = (p - 1) * (q - 1);
        this.e = RsaMath.findE(phi);
        this.d = RsaMath.modInverse(e, phi);
    }

    public long[] encrypt(String text) {
        long[] cipher = new long[text.length()];
        for (int i = 0; i < text.length(); i++)
            cipher[i] = RsaMath.modPow(text.charAt(i), e, n);
        return cipher;
    }

    public String decrypt(long[] cipher, long d, long n) {
        StringBuilder sb = new StringBuilder();
        for (long c : cipher)
            sb.append((char) RsaMath.modPow(c, d, n));
        return sb.toString();
    }
}