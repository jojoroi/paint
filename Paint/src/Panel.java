import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Main application window.
 * Hosts the toolbar (tool selection, colours, stroke width, undo)
 * and the Canvas.
 */
public class Panel extends JFrame {

    private Canvas canvas;
    private JButton btnUndo;

    // Current colour state
    private Color strokeColor = Color.BLACK;
    private Color fillColor   = null;

    public Panel() {
        setTitle("Paint");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        canvas = new Canvas(800, 560);
        add(buildToolbar(), BorderLayout.NORTH);
        add(canvas,         BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  Toolbar
    // ══════════════════════════════════════════════════════════════════════════
    private JToolBar buildToolbar() {
        JToolBar tb = new JToolBar("Алатке");
        tb.setFloatable(false);
        tb.setBackground(new Color(245, 245, 245));
        tb.setBorder(new MatteBorder(0, 0, 1, 0, new Color(200, 200, 200)));

        // ── tool buttons ──────────────────────────────────────────────────────
        ButtonGroup bg = new ButtonGroup();
        String[][] tools = {
            {"Линија",       "LINE"},
            {"Правоугаоник", "RECTANGLE"},
            {"Круг",         "CIRCLE"},
            {"Круг са рупом","DONUT"}
        };

        for (String[] t : tools) {
            JToggleButton btn = styledToggle(t[0]);
            final Canvas.Tool tool = Canvas.Tool.valueOf(t[1]);
            btn.addActionListener(e -> canvas.setTool(tool));
            bg.add(btn);
            tb.add(btn);
            if (t[1].equals("LINE")) btn.setSelected(true);
        }

        tb.addSeparator(new Dimension(12, 0));

        // ── stroke colour ─────────────────────────────────────────────────────
        tb.add(label("Ивица:"));
        JButton btnStroke = colorSwatch(strokeColor);
        btnStroke.setToolTipText("Боја ивице");
        btnStroke.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Боја ивице", strokeColor);
            if (c != null) {
                strokeColor = c;
                btnStroke.setBackground(c);
                canvas.setStrokeColor(c);
            }
        });
        tb.add(btnStroke);

        tb.addSeparator(new Dimension(8, 0));

        // ── fill colour ───────────────────────────────────────────────────────
        tb.add(label("Унутра:"));
        JButton btnFill = colorSwatch(Color.WHITE);
        btnFill.setToolTipText("Боја унутрашњости (кликни десно за 'без попуне')");
        btnFill.addActionListener(e -> {
            Color c = JColorChooser.showDialog(this, "Боја попуне", fillColor != null ? fillColor : Color.WHITE);
            if (c != null) {
                fillColor = c;
                btnFill.setBackground(c);
                canvas.setFillColor(c);
            }
        });
        btnFill.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    fillColor = null;
                    btnFill.setBackground(new Color(240, 240, 240));
                    // diagonal "no fill" indicator
                    btnFill.setText("∅");
                    canvas.clearFillColor();
                }
            }
        });
        tb.add(btnFill);

        tb.addSeparator(new Dimension(8, 0));

        // ── stroke width ──────────────────────────────────────────────────────
        tb.add(label("Дебљина:"));
        SpinnerNumberModel spinModel = new SpinnerNumberModel(2.0, 0.5, 20.0, 0.5);
        JSpinner spinner = new JSpinner(spinModel);
        spinner.setMaximumSize(new Dimension(70, 28));
        spinner.setPreferredSize(new Dimension(70, 28));
        spinner.setToolTipText("Дебљина линије");
        spinner.addChangeListener(e ->
            canvas.setStrokeWidth(((Double) spinModel.getValue()).floatValue()));
        tb.add(spinner);

        tb.addSeparator(new Dimension(12, 0));

        // ── undo ──────────────────────────────────────────────────────────────
        btnUndo = new JButton("↩ Undo");
        btnUndo.setFont(new Font("SansSerif", Font.BOLD, 12));
        btnUndo.setFocusPainted(false);
        btnUndo.setBackground(new Color(70, 130, 180));
        btnUndo.setForeground(Color.WHITE);
        btnUndo.setOpaque(true);
        btnUndo.setBorderPainted(false);
        btnUndo.setToolTipText("Поништи последњи потез  (Ctrl+Z)");
        btnUndo.addActionListener(e -> doUndo());
        tb.add(btnUndo);

        // Ctrl+Z globally
        KeyStroke ctrlZ = KeyStroke.getKeyStroke(KeyEvent.VK_Z, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ctrlZ, "undo");
        getRootPane().getActionMap().put("undo", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { doUndo(); }
        });

        return tb;
    }

    private void doUndo() {
        canvas.undo();
        btnUndo.setEnabled(canvas.canUndo());
    }

    // ── status bar ─────────────────────────────────────────────────────────────
    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 3));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, new Color(200, 200, 200)));
        bar.setBackground(new Color(248, 248, 248));
        bar.add(new JLabel("Клик: прва тачка  |  Клик 2: завршава облик  |  Десни клик на 'Унутра' = без попуне"));
        return bar;
    }

    // ── helpers ────────────────────────────────────────────────────────────────
    private JToggleButton styledToggle(String text) {
        JToggleButton b = new JToggleButton(text);
        b.setFocusPainted(false);
        b.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return b;
    }

    private JButton colorSwatch(Color c) {
        JButton b = new JButton("  ");
        b.setBackground(c);
        b.setOpaque(true);
        b.setBorderPainted(true);
        b.setPreferredSize(new Dimension(32, 24));
        b.setMaximumSize(new Dimension(32, 24));
        return b;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.PLAIN, 11));
        return l;
    }
}
