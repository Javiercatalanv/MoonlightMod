package moonlight.actualizador;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.plaf.basic.BasicScrollBarUI;

/** La ventana con el botón. Es un programa aparte: recibe la versión por la entrada y contesta con el código de salida. */
public final class Ventana {
    static final int LISTO = 10, AHORA_NO = 11;

    private static final int ANCHO = 460, ALTO = 400;
    private static final Color NOCHE = new Color(0x0B1024), HORIZONTE = new Color(0x26234F), LUNA = new Color(0xE9ECFF),
        TEXTO = new Color(0xE4E8FF), SUAVE = new Color(0xA3ABD6), LILA = new Color(0x8E7BFF), LILA_CLARO = new Color(0xA898FF);

    private final Publicada nueva;
    private final Path destino;
    private final JFrame marco;
    private final JLabel estado = new JLabel();
    private final Boton actualizar, despues = new Boton("Ahora no", false);
    private int avance = -1;

    public static void main(String[] nada) throws IOException {
        var datos = new Properties();
        datos.load(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var nueva = Publicada.de(datos);
        SwingUtilities.invokeLater(() -> {
            try {
                new Ventana(nueva, datos.getProperty("tengo", ""), Path.of(datos.getProperty("destino")));
            } catch (RuntimeException | Error falla) {
                System.exit(1);
            }
        });
    }

    private Ventana(Publicada nueva, String tengo, Path destino) {
        this.nueva = nueva;
        this.destino = destino;
        boolean primera = tengo.isEmpty();
        actualizar = new Boton(primera ? "Instalar" : "Actualizar", true);

        var fondo = new Cielo();
        poner(fondo, letrero("MoonLight", 25, Font.BOLD, TEXTO), 110, 30, 320, 34);
        poner(fondo, letrero(primera ? "Versión " + Version.bonita(nueva.version())
            : Version.bonita(tengo) + "  →  " + Version.bonita(nueva.version()), 15, Font.PLAIN, SUAVE), 110, 64, 320, 24);
        poner(fondo, letrero(primera ? "Falta instalar el mod" : "Hay una versión nueva", 16, Font.BOLD, TEXTO), 30, 116, 400, 24);

        var novedades = new JTextArea(nueva.novedades().isEmpty() ? "Mejoras y arreglos." : nueva.novedades());
        novedades.setEditable(false);
        novedades.setFocusable(false);
        novedades.setLineWrap(true);
        novedades.setWrapStyleWord(true);
        novedades.setOpaque(false);
        novedades.setForeground(SUAVE);
        novedades.setFont(letra(14, Font.PLAIN));
        novedades.setCaretPosition(0);
        var rollo = new JScrollPane(novedades, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        rollo.setBorder(null);
        rollo.setOpaque(false);
        rollo.getViewport().setOpaque(false);
        rollo.getVerticalScrollBar().setOpaque(false);
        rollo.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        rollo.getVerticalScrollBar().setUnitIncrement(14);
        rollo.getVerticalScrollBar().setUI(new Rollo());
        poner(fondo, rollo, 30, 146, 400, 138);

        estado.setFont(letra(13, Font.PLAIN));
        estado.setForeground(SUAVE);
        poner(fondo, estado, 30, 292, 400, 20);
        poner(fondo, despues, 30, 336, 130, 42);
        poner(fondo, actualizar, 172, 336, 258, 42);
        actualizar.addActionListener(e -> bajar());
        despues.addActionListener(e -> System.exit(AHORA_NO));

        marco = new JFrame("MoonLight");
        marco.setIconImages(List.of(icono(16), icono(32), icono(64)));
        marco.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        marco.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                System.exit(AHORA_NO);
            }
        });
        marco.setContentPane(fondo);
        marco.setResizable(false);
        marco.pack();
        marco.setLocationRelativeTo(null);
        marco.getRootPane().setDefaultButton(actualizar);
        marco.setAlwaysOnTop(true);
        marco.setVisible(true);
        marco.toFront();
        actualizar.requestFocusInWindow();

        // Si cierran el juego, esto no se queda solo en la pantalla.
        var juego = ProcessHandle.current().parent();
        new Timer(1000, e -> {
            if (juego.isPresent() && !juego.get().isAlive()) System.exit(AHORA_NO);
        }).start();
    }

    private void bajar() {
        actualizar.setEnabled(false);
        despues.setEnabled(false);
        avance = 0;
        estado.setText("Descargando…");
        marco.repaint();
        new Thread(() -> {
            try {
                nueva.bajar(destino, van -> SwingUtilities.invokeLater(() -> {
                    avance = van;
                    estado.setText("Descargando… " + van + " %");
                    marco.repaint();
                }));
                SwingUtilities.invokeLater(() -> {
                    estado.setText("Listo. Abriendo Minecraft…");
                    var cierra = new Timer(700, e -> System.exit(LISTO));
                    cierra.start();
                });
            } catch (IOException falla) {
                SwingUtilities.invokeLater(() -> {
                    avance = -1;
                    estado.setText("No se pudo descargar. Revisa tu internet.");
                    actualizar.setText("Reintentar");
                    despues.setText("Jugar así");
                    actualizar.setEnabled(true);
                    despues.setEnabled(true);
                    marco.repaint();
                });
            }
        }, "descarga").start();
    }

    private static void poner(JPanel donde, java.awt.Component que, int x, int y, int ancho, int alto) {
        que.setBounds(x, y, ancho, alto);
        donde.add(que);
    }

    private static JLabel letrero(String texto, int alto, int estilo, Color color) {
        var letrero = new JLabel(texto);
        letrero.setFont(letra(alto, estilo));
        letrero.setForeground(color);
        return letrero;
    }

    private static final String FAMILIA = List.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
        .contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;

    private static Font letra(int alto, int estilo) {
        return new Font(FAMILIA, estilo, alto);
    }

    private static Graphics2D suave(Graphics g) {
        var g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    /** Una luna creciente dentro de ese cuadrado. */
    private static void luna(Graphics2D g, double x, double y, double lado) {
        var luna = new Area(new Ellipse2D.Double(x, y, lado, lado));
        luna.subtract(new Area(new Ellipse2D.Double(x + lado * 0.3, y - lado * 0.08, lado * 0.88, lado * 0.88)));
        g.setColor(LUNA);
        g.fill(luna);
    }

    private static BufferedImage icono(int lado) {
        var imagen = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        var g = suave(imagen.getGraphics());
        g.setColor(HORIZONTE);
        g.fill(new Ellipse2D.Double(0, 0, lado, lado));
        luna(g, lado * 0.2, lado * 0.2, lado * 0.6);
        g.dispose();
        return imagen;
    }

    private final class Cielo extends JPanel {
        Cielo() {
            super(null);
            setPreferredSize(new Dimension(ANCHO, ALTO));
        }

        @Override
        protected void paintComponent(Graphics pinta) {
            var g = suave(pinta);
            g.setPaint(new GradientPaint(0, 0, NOCHE, 0, ALTO, HORIZONTE));
            g.fillRect(0, 0, getWidth(), getHeight());
            var azar = new Random(7);
            for (int n = 0; n < 60; n++) {
                double lado = 0.8 + azar.nextDouble() * 1.4;
                g.setColor(new Color(255, 255, 255, 25 + azar.nextInt(90)));
                g.fill(new Ellipse2D.Double(azar.nextInt(ANCHO), azar.nextInt(110), lado, lado));
            }
            g.setPaint(new RadialGradientPaint(62, 60, 60, new float[] {0, 1}, new Color[] {new Color(0x55B9B0FF, true), new Color(0x00B9B0FF, true)}));
            g.fillRect(0, 0, 130, 125);
            luna(g, 36, 34, 52);
            if (avance >= 0) {
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRoundRect(30, 318, 400, 6, 6, 6);
                g.setColor(LILA_CLARO);
                g.fillRoundRect(30, 318, Math.max(6, 4 * avance), 6, 6, 6);
            }
            g.dispose();
        }
    }

    private static final class Boton extends JButton {
        private final boolean principal;

        Boton(String texto, boolean principal) {
            super(texto);
            this.principal = principal;
            setFont(letra(15, principal ? Font.BOLD : Font.PLAIN));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics pinta) {
            var g = suave(pinta);
            boolean encima = getModel().isRollover() && isEnabled();
            if (principal) {
                g.setColor(!isEnabled() ? new Color(0x4A4580) : encima ? LILA_CLARO : LILA);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            } else {
                g.setColor(new Color(255, 255, 255, encima ? 34 : 14));
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            }
            if (isFocusOwner()) {
                g.setColor(new Color(255, 255, 255, 150));
                g.setStroke(new BasicStroke(1.5F));
                g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            }
            g.setFont(getFont());
            g.setColor(!isEnabled() ? SUAVE : principal ? NOCHE : TEXTO);
            var medida = g.getFontMetrics();
            g.drawString(getText(), (getWidth() - medida.stringWidth(getText())) / 2, (getHeight() - medida.getHeight()) / 2 + medida.getAscent());
            g.dispose();
        }
    }

    private static final class Rollo extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int hacia) {
            return nada();
        }

        @Override
        protected JButton createIncreaseButton(int hacia) {
            return nada();
        }

        private static JButton nada() {
            var nada = new JButton();
            nada.setPreferredSize(new Dimension(0, 0));
            return nada;
        }

        @Override
        protected void paintTrack(Graphics g, javax.swing.JComponent c, java.awt.Rectangle donde) {}

        @Override
        protected void paintThumb(Graphics pinta, javax.swing.JComponent c, java.awt.Rectangle donde) {
            var g = suave(pinta);
            g.setColor(new Color(255, 255, 255, 60));
            g.fillRoundRect(donde.x + 2, donde.y, donde.width - 3, donde.height, 6, 6);
            g.dispose();
        }
    }
}
