import javax.swing.*;
import javax.swing.border.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;

public class RsaApp extends JFrame {

    static final Color BG     = new Color(18, 18, 22);
    static final Color PANEL  = new Color(28, 28, 34);
    static final Color CARD   = new Color(36, 36, 44);
    static final Color ACCENT = new Color(99, 102, 241);
    static final Color FG     = new Color(240, 240, 245);
    static final Color MUTED  = new Color(140, 140, 160);
    static final Color BORDER = new Color(55, 55, 68);

    static final Font MONO   = new Font("Monospaced", Font.PLAIN, 13);
    static final Font MONO_S = new Font("Monospaced", Font.PLAIN, 11);
    static final Font SANS   = new Font("SansSerif", Font.PLAIN, 13);
    static final Font SANS_B = new Font("SansSerif", Font.BOLD, 13);
    static final Font TITLE  = new Font("SansSerif", Font.BOLD, 20);

    RsaCore rsa = new RsaCore();
    long[] lastCipher = null;
    String lastFile = null;

    JTextField fP, fQ;
    JLabel lbN, lbPhi, lbE, lbD;
    JTextArea logArea;
    JTextArea encInput, encOutput;
    JLabel encPubKey, encCount;
    JTextField decN, decE;
    JTextArea decInput, decOutput, decLog;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RsaApp().setVisible(true));
    }

    public RsaApp() {
        super("RSA Encryption System - Level B");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 660);
        setMinimumSize(new Dimension(700, 540));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        buildUI();
    }

    void buildUI() {
        setLayout(new BorderLayout());

        // Шапка
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(12, 20, 12, 20)));
        JLabel title = new JLabel("RSA Cryptosystem");
        title.setFont(TITLE);
        title.setForeground(FG);
        JLabel badge = new JLabel("  Level B - no library  ");
        badge.setFont(new Font("SansSerif", Font.BOLD, 11));
        badge.setForeground(Color.WHITE);
        badge.setBackground(ACCENT);
        badge.setOpaque(true);
        badge.setBorder(new EmptyBorder(4, 8, 4, 8));
        header.add(title, BorderLayout.WEST);
        header.add(badge, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Вкладки
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG);
        tabs.setForeground(FG);
        tabs.setFont(SANS_B);

        tabs.addTab("  Key Setup  ", buildKeyPanel());
        tabs.addTab("  Encrypt  ",   buildEncryptPanel());
        tabs.addTab("  Decrypt  ",   buildDecryptPanel());

        // Цвет текста вкладок
        for (int i = 0; i < tabs.getTabCount(); i++) {
            tabs.setForegroundAt(i, FG);
            tabs.setBackgroundAt(i, PANEL);
        }

        add(tabs, BorderLayout.CENTER);
    }

    // ── Key Setup ──────────────────────────────────────────────
    JPanel buildKeyPanel() {
        JPanel root = panel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel top = panel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0, 0, 0, 10);
        g.fill = GridBagConstraints.HORIZONTAL;
        fP = field("61");
        fQ = field("53");
        g.weightx = 0.3; g.gridx = 0; top.add(labeledField("Prime  p", fP), g);
        g.gridx = 1;                   top.add(labeledField("Prime  q", fQ), g);
        g.gridx = 2; g.weightx = 0; g.insets = new Insets(0, 0, 0, 0);
        JButton btnGen = accentBtn("Calculate Keys");
        btnGen.addActionListener(e -> onGenerateKeys());
        top.add(btnGen, g);
        root.add(top, BorderLayout.NORTH);

        JPanel cards = panel(new GridLayout(1, 4, 10, 0));
        lbN   = paramVal("--"); lbPhi = paramVal("--");
        lbE   = paramVal("--"); lbD   = paramVal("--");
        cards.add(paramCard("n = p x q",   lbN));
        cards.add(paramCard("phi(n)",       lbPhi));
        cards.add(paramCard("e (public)",   lbE));
        cards.add(paramCard("d (private)",  lbD));
        root.add(cards, BorderLayout.CENTER);

        logArea = area();
        logArea.setEditable(false);
        logArea.setText("Enter p and q, then click Calculate Keys.");
        JScrollPane sp = scroll(logArea);
        sp.setBorder(titled("Step-by-step log"));
        sp.setPreferredSize(new Dimension(0, 230));
        root.add(sp, BorderLayout.SOUTH);

        return root;
    }

    void onGenerateKeys() {
        try {
            long p = Long.parseLong(fP.getText().trim());
            long q = Long.parseLong(fQ.getText().trim());
            if (!RsaMath.isPrime(p) || !RsaMath.isPrime(q)) {
                err("Both p and q must be prime!"); return;
            }
            if (p == q) { err("p and q must be different!"); return; }
            rsa.generateKeys(p, q);
            lbN.setText(String.valueOf(rsa.n));
            lbPhi.setText(String.valueOf(rsa.phi));
            lbE.setText(String.valueOf(rsa.e));
            lbD.setText(String.valueOf(rsa.d));
            logArea.setText(RsaMath.buildKeyLog(p, q, rsa.n, rsa.phi, rsa.e, rsa.d));
            encPubKey.setText("Public key: (n=" + rsa.n + ",  e=" + rsa.e + ")");
        } catch (NumberFormatException ex) {
            err("Enter valid numbers for p and q.");
        }
    }

    // ── Encrypt ────────────────────────────────────────────────
    JPanel buildEncryptPanel() {
        JPanel root = panel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        encPubKey = new JLabel("Generate keys first (Key Setup tab)");
        encPubKey.setFont(SANS);
        encPubKey.setForeground(MUTED);
        encCount = new JLabel("");
        encCount.setFont(MONO_S);
        encCount.setForeground(MUTED);
        JPanel bar = panel(new BorderLayout());
        bar.setBorder(new EmptyBorder(0, 0, 6, 0));
        bar.add(encPubKey, BorderLayout.WEST);
        bar.add(encCount, BorderLayout.EAST);
        root.add(bar, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setBackground(BG);
        split.setBorder(null);
        split.setResizeWeight(0.5);
        split.setDividerSize(6);
        encInput  = area();
        encOutput = area();
        encOutput.setEditable(false);
        JScrollPane spIn  = scroll(encInput);
        JScrollPane spOut = scroll(encOutput);
        spIn .setBorder(titled("Plaintext - type your message here"));
        spOut.setBorder(titled("Ciphertext - encrypted numbers"));
        split.setLeftComponent(spIn);
        split.setRightComponent(spOut);
        root.add(split, BorderLayout.CENTER);

        JPanel btns = panel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setBorder(new EmptyBorder(8, 0, 0, 0));
        JButton btnEnc  = accentBtn("Encrypt");
        JButton btnSave = plainBtn("Save to file");
        JButton btnCopy = plainBtn("Copy");
        btnEnc .addActionListener(e -> onEncrypt());
        btnSave.addActionListener(e -> onSave());
        btnCopy.addActionListener(e -> { encOutput.selectAll(); encOutput.copy(); });
        btns.add(btnEnc);
        btns.add(btnSave);
        btns.add(btnCopy);
        root.add(btns, BorderLayout.SOUTH);

        return root;
    }

    void onEncrypt() {
        if (rsa.n == 0) { err("Generate keys first!"); return; }
        String text = encInput.getText();
        if (text.isEmpty()) { err("Enter text to encrypt."); return; }
        for (char c : text.toCharArray())
            if (c >= rsa.n) { err("Character '" + c + "' >= n. Use larger primes."); return; }
        lastCipher = rsa.encrypt(text);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lastCipher.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(lastCipher[i]);
        }
        encOutput.setText(sb.toString());
        encCount.setText(text.length() + " characters encrypted");
    }

    void onSave() {
        if (lastCipher == null) { err("Encrypt something first!"); return; }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("encrypted.txt"));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            lastFile = fc.getSelectedFile().getAbsolutePath();
            FileStorage.save(lastFile, rsa.n, rsa.e, lastCipher);
            JOptionPane.showMessageDialog(this,
                    "Saved to:\n" + lastFile, "Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) { err("Save failed: " + ex.getMessage()); }
    }

    // ── Decrypt ────────────────────────────────────────────────
    JPanel buildDecryptPanel() {
        JPanel root = panel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel top = panel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0, 0, 0, 10);
        g.fill = GridBagConstraints.HORIZONTAL;
        decN = field("");
        decE = field("");
        g.weightx = 0.35; g.gridx = 0; top.add(labeledField("n (modulus)", decN), g);
        g.gridx = 1;                    top.add(labeledField("e (public exp)", decE), g);
        g.gridx = 2; g.weightx = 0; g.insets = new Insets(0, 0, 0, 8);
        JButton btnLoad = plainBtn("Load file");
        btnLoad.addActionListener(e -> onLoad());
        top.add(btnLoad, g);
        g.gridx = 3; g.insets = new Insets(0, 0, 0, 0);
        JButton btnDec = accentBtn("Decrypt");
        btnDec.addActionListener(e -> onDecrypt());
        top.add(btnDec, g);
        root.add(top, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setBackground(BG);
        split.setBorder(null);
        split.setResizeWeight(0.5);
        split.setDividerSize(6);
        decInput  = area();
        decOutput = area();
        decOutput.setEditable(false);
        JScrollPane spIn  = scroll(decInput);
        JScrollPane spOut = scroll(decOutput);
        spIn .setBorder(titled("Ciphertext - paste numbers here"));
        spOut.setBorder(titled("Decrypted text"));
        split.setLeftComponent(spIn);
        split.setRightComponent(spOut);
        root.add(split, BorderLayout.CENTER);

        decLog = area();
        decLog.setEditable(false);
        JScrollPane spLog = scroll(decLog);
        spLog.setBorder(titled("Decryption log"));
        spLog.setPreferredSize(new Dimension(0, 150));
        JPanel bottom = panel(new BorderLayout(0, 6));
        bottom.setBorder(new EmptyBorder(8, 0, 0, 0));
        bottom.add(spLog, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    void onLoad() {
        JFileChooser fc = new JFileChooser();
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        if (lastFile != null) fc.setSelectedFile(new File(lastFile));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            FileStorage.LoadedData data = FileStorage.load(
                    fc.getSelectedFile().getAbsolutePath());
            decN.setText(String.valueOf(data.n()));
            decE.setText(String.valueOf(data.e()));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < data.cipher().length; i++) {
                if (i > 0) sb.append(" ");
                sb.append(data.cipher()[i]);
            }
            decInput.setText(sb.toString());
        } catch (Exception ex) { err("Load failed: " + ex.getMessage()); }
    }

    void onDecrypt() {
        try {
            long n = Long.parseLong(decN.getText().trim());
            long e = Long.parseLong(decE.getText().trim());
            String[] parts = decInput.getText().trim().split("\\s+");
            long[] cipher = new long[parts.length];
            for (int i = 0; i < parts.length; i++)
                cipher[i] = Long.parseLong(parts[i]);

            long[] factors = RsaMath.factorN(n);
            if (factors == null) {
                err("Cannot factor n=" + n + ". Use smaller primes."); return;
            }
            long p = factors[0], q = factors[1];
            long phi = (p - 1) * (q - 1);
            long d = RsaMath.modInverse(e, phi);

            String plain = rsa.decrypt(cipher, d, n);
            decOutput.setText(plain);

            StringBuilder log = new StringBuilder();
            log.append(RsaMath.buildDecryptLog(n, e, p, q, phi, d));
            log.append("\nFirst characters:\n");
            for (int i = 0; i < Math.min(5, cipher.length); i++) {
                long m = RsaMath.modPow(cipher[i], d, n);
                log.append("  [").append(i).append("] ")
                        .append(cipher[i]).append(" => ").append(m)
                        .append(" => '").append((char) m).append("'\n");
            }
            if (cipher.length > 5)
                log.append("  ... (").append(cipher.length - 5).append(" more)\n");
            log.append("\nResult: \"").append(plain).append("\"");
            decLog.setText(log.toString());

        } catch (NumberFormatException ex) {
            err("Check that n, e, and ciphertext contain only numbers.");
        }
    }

    // ── Helpers ────────────────────────────────────────────────
    JPanel panel(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(BG);
        return p;
    }

    JTextField field(String val) {
        JTextField f = new JTextField(val);
        f.setFont(MONO);
        f.setBackground(CARD);
        f.setForeground(FG);
        f.setCaretColor(FG);
        f.setBorder(new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        return f;
    }

    JTextArea area() {
        JTextArea a = new JTextArea();
        a.setFont(MONO_S);
        a.setBackground(CARD);
        a.setForeground(FG);
        a.setCaretColor(FG);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(8, 10, 8, 10));
        return a;
    }

    JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBackground(BG);
        sp.getViewport().setBackground(CARD);
        sp.setBorder(new LineBorder(BORDER, 1, true));
        return sp;
    }

    TitledBorder titled(String text) {
        TitledBorder tb = BorderFactory.createTitledBorder(
                new LineBorder(BORDER, 1, true), "  " + text + "  ");
        tb.setTitleFont(new Font("SansSerif", Font.PLAIN, 11));
        tb.setTitleColor(MUTED);
        return tb;
    }

    JButton accentBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS_B);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9, 18, 9, 18));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(ACCENT.darker()); }
            public void mouseExited(MouseEvent e)  { b.setBackground(ACCENT); }
        });
        return b;
    }

    JButton plainBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS);
        b.setBackground(CARD);
        b.setForeground(FG);
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(8, 14, 8, 14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(BORDER); }
            public void mouseExited(MouseEvent e)  { b.setBackground(CARD); }
        });
        return b;
    }

    JPanel labeledField(String label, JTextField f) {
        JPanel p = panel(new BorderLayout(0, 4));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(MUTED);
        p.add(lbl, BorderLayout.NORTH);
        p.add(f, BorderLayout.CENTER);
        return p;
    }

    JLabel paramVal(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 20));
        l.setForeground(FG);
        return l;
    }

    JPanel paramCard(String label, JLabel val) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER, 1, true),
                new EmptyBorder(12, 10, 12, 10)));
        JLabel lbl = new JLabel(label, SwingConstants.CENTER);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lbl.setForeground(MUTED);
        card.add(lbl, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        return card;
    }

    void err(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}