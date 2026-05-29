import javax.swing.*;
import javax.swing.border.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.*;
import java.io.File;

public class RsaApp extends JFrame {

    // ── colours ──────────────────────────────────────────────
    static final Color BG       = new Color(18, 18, 22);
    static final Color PANEL    = new Color(28, 28, 34);
    static final Color CARD     = new Color(36, 36, 44);
    static final Color ACCENT   = new Color(99, 102, 241);
    static final Color ACCENT2  = new Color(139, 92, 246);
    static final Color SUCCESS  = new Color(34, 197, 94);
    static final Color DANGER   = new Color(239, 68, 68);
    static final Color FG       = new Color(240, 240, 245);
    static final Color MUTED    = new Color(140, 140, 160);
    static final Color BORDER   = new Color(55, 55, 68);
    static final Font  MONO     = new Font("JetBrains Mono", Font.PLAIN, 13);
    static final Font  MONO_SM  = new Font("JetBrains Mono", Font.PLAIN, 11);
    static final Font  SANS     = new Font("Segoe UI", Font.PLAIN, 13);
    static final Font  SANS_B   = new Font("Segoe UI", Font.BOLD, 13);
    static final Font  TITLE    = new Font("Segoe UI", Font.BOLD, 22);

    // ── state ────────────────────────────────────────────────
    RsaCore rsa = new RsaCore();
    long[] lastCipher = null;
    String lastFile = null;

    // ── tabs ─────────────────────────────────────────────────
    JTabbedPane tabs;

    // Key Setup
    JTextField fP, fQ;
    JLabel lbN, lbPhi, lbE, lbD;
    JTextArea logArea;

    // Encrypt
    JTextArea encInput, encOutput;
    JLabel encPubKey, encCount;

    // Decrypt
    JTextField decN, decE;
    JTextArea decInput, decOutput;
    JTextArea decLog;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new RsaApp().setVisible(true);
        });
    }

    public RsaApp() {
        super("RSA Cryptosystem — Level B");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(820, 680);
        setMinimumSize(new Dimension(720, 560));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);

        buildUI();
    }


    void buildUI() {
        setLayout(new BorderLayout(0, 0));

        // header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(new CompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(14, 20, 14, 20)));
        JLabel title = new JLabel("RSA Cryptosystem");
        title.setFont(TITLE); title.setForeground(FG);
        JLabel badge = badge("Level B — no library", ACCENT);
        header.add(title, BorderLayout.WEST);
        header.add(badge, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // tabs
        tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.setBackground(BG);
        tabs.setForeground(FG);
        tabs.setFont(SANS_B);
        tabs.addTab("🔑  Key Setup",  buildKeyPanel());
        tabs.addTab("🔒  Encrypt",    buildEncryptPanel());
        tabs.addTab("🔓  Decrypt",    buildDecryptPanel());
        add(tabs, BorderLayout.CENTER);
    }

    //  Key Setup
    JPanel buildKeyPanel() {
        JPanel root = dark(new JPanel(new BorderLayout(0, 12)));
        root.setBorder(pad(16));

        // input row
        JPanel top = dark(new JPanel(new GridBagLayout()));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0, 0, 0, 12); g.fill = GridBagConstraints.HORIZONTAL;

        fP = styledField("61"); fQ = styledField("53");
        g.weightx = 0.3; g.gridx=0; top.add(labeledField("Prime  p", fP), g);
        g.gridx=1;       top.add(labeledField("Prime  q", fQ), g);
        g.gridx=2; g.weightx=0; g.insets=new Insets(0,0,0,0);
        JButton btnGen = accentBtn("Calculate Keys");
        btnGen.addActionListener(e -> onGenerateKeys());
        top.add(btnGen, g);
        root.add(top, BorderLayout.NORTH);

        // param cards
        JPanel cards = dark(new JPanel(new GridLayout(1, 4, 10, 0)));
        lbN   = paramLabel("—"); lbPhi = paramLabel("—");
        lbE   = paramLabel("—"); lbD   = paramLabel("—");
        cards.add(paramCard("n = p × q",       lbN));
        cards.add(paramCard("Φ(n)",             lbPhi));
        cards.add(paramCard("e  (public exp)",  lbE));
        cards.add(paramCard("d  (private key)", lbD));
        root.add(cards, BorderLayout.CENTER);

        // log
        logArea = styledArea();
        logArea.setEditable(false);
        logArea.setText("Enter p and q, then click Calculate Keys.");
        JScrollPane sp = scroll(logArea);
        sp.setBorder(titledBorder("Step-by-step calculation log"));
        root.add(sp, BorderLayout.SOUTH);
        sp.setPreferredSize(new Dimension(0, 240));

        return root;
    }

    void onGenerateKeys() {
        try {
            long p = Long.parseLong(fP.getText().trim());
            long q = Long.parseLong(fQ.getText().trim());
            if (!RsaMath.isPrime(p) || !RsaMath.isPrime(q)) {
                error("Both p and q must be prime numbers!"); return;
            }
            if (p == q) { error("p and q must be different!"); return; }

            rsa.generateKeys(p, q);

            lbN.setText(String.valueOf(rsa.n));
            lbPhi.setText(String.valueOf(rsa.phi));
            lbE.setText(String.valueOf(rsa.e));
            lbD.setText(String.valueOf(rsa.d));

            logArea.setText(RsaMath.buildKeyLog(p, q, rsa.n, rsa.phi, rsa.e, rsa.d));
            encPubKey.setText("Public key: (n=" + rsa.n + ",  e=" + rsa.e + ")");
        } catch (NumberFormatException ex) {
            error("Enter valid integer numbers for p and q.");
        }
    }

    //  ENCRYPT
    JPanel buildEncryptPanel() {
        JPanel root = dark(new JPanel(new BorderLayout(0, 10)));
        root.setBorder(pad(16));

        // top info bar
        encPubKey = new JLabel("Generate keys first (Key Setup tab)");
        encPubKey.setFont(SANS); encPubKey.setForeground(MUTED);
        encCount = new JLabel("");
        encCount.setFont(MONO_SM); encCount.setForeground(MUTED);
        JPanel bar = dark(new JPanel(new BorderLayout()));
        bar.setBorder(new EmptyBorder(0,0,8,0));
        bar.add(encPubKey, BorderLayout.WEST);
        bar.add(encCount, BorderLayout.EAST);
        root.add(bar, BorderLayout.NORTH);

        // split
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setBackground(BG); split.setBorder(null);
        split.setResizeWeight(0.5);
        split.setDividerSize(6);

        encInput = styledArea();
        encInput.setToolTipText("Type your plaintext here");
        JScrollPane spIn = scroll(encInput);
        spIn.setBorder(titledBorder("Plaintext"));

        encOutput = styledArea(); encOutput.setEditable(false);
        JScrollPane spOut = scroll(encOutput);
        spOut.setBorder(titledBorder("Ciphertext  (space-separated integers)"));

        split.setLeftComponent(spIn);
        split.setRightComponent(spOut);
        root.add(split, BorderLayout.CENTER);

        // buttons
        JPanel btns = dark(new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0)));
        btns.setBorder(new EmptyBorder(8,0,0,0));
        JButton btnEnc  = accentBtn("🔒  Encrypt");
        JButton btnSave = btn("💾  Save to file");
        JButton btnCopy = btn("📋  Copy ciphertext");
        btnEnc .addActionListener(e -> onEncrypt());
        btnSave.addActionListener(e -> onSaveFile());
        btnCopy.addActionListener(e -> copyText(encOutput));
        btns.add(btnEnc); btns.add(btnSave); btns.add(btnCopy);
        root.add(btns, BorderLayout.SOUTH);

        return root;
    }

    void onEncrypt() {
        if (rsa.n == 0) { error("Generate RSA keys first!"); return; }
        String text = encInput.getText();
        if (text.isEmpty()) { error("Enter text to encrypt."); return; }

        // check all chars fit in n
        for (char c : text.toCharArray()) {
            if (c >= rsa.n) {
                error("Character '" + c + "' (code " + (int)c + ") >= n=" + rsa.n + ". Use larger primes."); return;
            }
        }

        lastCipher = rsa.encrypt(text);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lastCipher.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(lastCipher[i]);
        }
        encOutput.setText(sb.toString());
        encCount.setText(text.length() + " characters encrypted");
    }

    void onSaveFile() {
        if (lastCipher == null) { error("Encrypt something first!"); return; }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("encrypted.txt"));
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            lastFile = fc.getSelectedFile().getAbsolutePath();
            FileStorage.save(lastFile, rsa.n, rsa.e, lastCipher);
            JOptionPane.showMessageDialog(this,
                    "Saved to:\n" + lastFile, "Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            error("Could not save file: " + ex.getMessage());
        }
    }

    // DESCRYPT
    JPanel buildDecryptPanel() {
        JPanel root = dark(new JPanel(new BorderLayout(0, 10)));
        root.setBorder(pad(16));

        // top fields
        JPanel top = dark(new JPanel(new GridBagLayout()));
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(0,0,0,12); g.fill = GridBagConstraints.HORIZONTAL;
        decN = styledField(""); decE = styledField("");
        g.weightx=0.35; g.gridx=0; top.add(labeledField("n (modulus)",      decN), g);
        g.gridx=1;                  top.add(labeledField("e (public exp)",   decE), g);
        g.gridx=2; g.weightx=0; g.insets=new Insets(0,0,0,8);
        JButton btnLoad = btn("📂  Load file");
        btnLoad.addActionListener(e -> onLoadFile());
        top.add(btnLoad, g);
        g.gridx=3; g.insets=new Insets(0,0,0,0);
        JButton btnDec = accentBtn("🔓  Decrypt");
        btnDec.addActionListener(e -> onDecrypt());
        top.add(btnDec, g);
        root.add(top, BorderLayout.NORTH);

        // split
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setBackground(BG); split.setBorder(null);
        split.setResizeWeight(0.5); split.setDividerSize(6);

        decInput  = styledArea();
        decOutput = styledArea(); decOutput.setEditable(false);
        JScrollPane spIn  = scroll(decInput);  spIn .setBorder(titledBorder("Ciphertext  (space-separated integers)"));
        JScrollPane spOut = scroll(decOutput); spOut.setBorder(titledBorder("Decrypted plaintext"));
        split.setLeftComponent(spIn);
        split.setRightComponent(spOut);
        root.add(split, BorderLayout.CENTER);

        // log
        decLog = styledArea(); decLog.setEditable(false);
        JScrollPane spLog = scroll(decLog);
        spLog.setBorder(titledBorder("Decryption log"));
        spLog.setPreferredSize(new Dimension(0, 150));

        JPanel bottom = dark(new JPanel(new BorderLayout(0,8)));
        bottom.setBorder(new EmptyBorder(8,0,0,0));

        JPanel btns = dark(new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)));
        JButton btnCopy = btn("📋  Copy plaintext");
        btnCopy.addActionListener(e -> copyText(decOutput));
        btns.add(btnCopy);

        bottom.add(spLog, BorderLayout.CENTER);
        bottom.add(btns, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    void onLoadFile() {
        JFileChooser fc = new JFileChooser();
        fc.addChoosableFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        if (lastFile != null) fc.setSelectedFile(new File(lastFile));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            FileStorage.LoadedData data = FileStorage.load(fc.getSelectedFile().getAbsolutePath());
            decN.setText(String.valueOf(data.n()));
            decE.setText(String.valueOf(data.e()));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < data.cipher().length; i++) {
                if (i > 0) sb.append(" ");
                sb.append(data.cipher()[i]);
            }
            decInput.setText(sb.toString());
        } catch (Exception ex) {
            error("Could not load file: " + ex.getMessage());
        }
    }

    void onDecrypt() {
        try {
            long n = Long.parseLong(decN.getText().trim());
            long e = Long.parseLong(decE.getText().trim());
            String[] parts = decInput.getText().trim().split("\\s+");
            long[] cipher = new long[parts.length];
            for (int i = 0; i < parts.length; i++) cipher[i] = Long.parseLong(parts[i]);

            long[] factors = RsaMath.factorN(n);
            if (factors == null) { error("Cannot factor n=" + n + ". Use smaller primes."); return; }
            long p = factors[0], q = factors[1];
            long phi = (p-1)*(q-1);
            long d = RsaMath.modInverse(e, phi);

            String plain = rsa.decrypt(cipher, d, n);
            decOutput.setText(plain);

            StringBuilder log = new StringBuilder();
            log.append(RsaMath.buildDecryptLog(n, e, p, q, phi, d));
            log.append("\nFirst characters:\n");
            for (int i = 0; i < Math.min(5, cipher.length); i++) {
                long m = RsaMath.modPow(cipher[i], d, n);
                log.append("  cipher[").append(i).append("]=").append(cipher[i])
                        .append("  →  ").append(m).append("  →  '").append((char)m).append("'\n");
            }
            if (cipher.length > 5) log.append("  ... (").append(cipher.length-5).append(" more)\n");
            log.append("\nResult: \"").append(plain).append("\"");
            decLog.setText(log.toString());

        } catch (NumberFormatException ex) {
            error("Check that n, e, and ciphertext contain only numbers.");
        }
    }

    //  helpers
    JPanel dark(JPanel p) { p.setBackground(BG); return p; }

    EmptyBorder pad(int n) { return new EmptyBorder(n,n,n,n); }

    JTextField styledField(String val) {
        JTextField f = new JTextField(val);
        f.setFont(MONO); f.setBackground(CARD); f.setForeground(FG);
        f.setCaretColor(FG); f.setBorder(new CompoundBorder(
                new LineBorder(BORDER, 1, true), new EmptyBorder(6,10,6,10)));
        return f;
    }

    JTextArea styledArea() {
        JTextArea a = new JTextArea();
        a.setFont(MONO_SM); a.setBackground(CARD); a.setForeground(FG);
        a.setCaretColor(FG); a.setLineWrap(true); a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(8,10,8,10));
        return a;
    }

    JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBackground(BG);
        sp.getViewport().setBackground(CARD);
        sp.setBorder(new LineBorder(BORDER, 1, true));
        return sp;
    }

    TitledBorder titledBorder(String text) {
        TitledBorder tb = BorderFactory.createTitledBorder(
                new LineBorder(BORDER, 1, true), "  " + text + "  ");
        tb.setTitleFont(new Font("Segoe UI", Font.PLAIN, 11));
        tb.setTitleColor(MUTED);
        return tb;
    }

    JButton accentBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS_B); b.setBackground(ACCENT); b.setForeground(Color.WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(9,18,9,18));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(ACCENT2); }
            public void mouseExited (MouseEvent e) { b.setBackground(ACCENT); }
        });
        return b;
    }

    JButton btn(String text) {
        JButton b = new JButton(text);
        b.setFont(SANS); b.setBackground(CARD); b.setForeground(FG);
        b.setFocusPainted(false); b.setBorder(new CompoundBorder(
                new LineBorder(BORDER,1,true), new EmptyBorder(8,14,8,14)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(BORDER); }
            public void mouseExited (MouseEvent e) { b.setBackground(CARD); }
        });
        return b;
    }

    JLabel badge(String text, Color bg) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 11));
        l.setForeground(Color.WHITE); l.setBackground(bg); l.setOpaque(true);
        l.setBorder(new EmptyBorder(4,10,4,10));
        return l;
    }

    JLabel paramLabel(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", Font.BOLD, 20));
        l.setForeground(FG);
        return l;
    }

    JPanel paramCard(String labelText, JLabel value) {
        JPanel card = new JPanel(new BorderLayout(0,6));
        card.setBackground(CARD);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER,1,true), new EmptyBorder(14,12,14,12)));
        JLabel lbl = new JLabel(labelText, SwingConstants.CENTER);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lbl.setForeground(MUTED);
        card.add(lbl, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }

    JPanel labeledField(String label, JTextField field) {
        JPanel p = dark(new JPanel(new BorderLayout(0,4)));
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI",Font.PLAIN,11));
        lbl.setForeground(MUTED);
        p.add(lbl, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    void copyText(JTextArea area) {
        area.selectAll();
        area.copy();
        area.select(0,0);
    }

    void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}