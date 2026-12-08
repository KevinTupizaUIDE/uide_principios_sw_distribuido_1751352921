package client;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

/**
 * PicturePanel: panel que muestra la imagen recibida del servidor, escalada y centrada.
 */
public class PicturePanel extends JPanel {

    private BufferedImage imagen;
    private String textoVacio = "Sin imagen";

    public PicturePanel() {
        setPreferredSize(new Dimension(480, 320));
        setBackground(new Color(30, 30, 36));
    }

    public void setImagen(BufferedImage img) {
        this.imagen = img;
        repaint();
    }

    public void setTextoVacio(String t) {
        this.textoVacio = t;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (imagen == null) {
            g2.setColor(Color.LIGHT_GRAY);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
            int w = g2.getFontMetrics().stringWidth(textoVacio);
            g2.drawString(textoVacio, (getWidth() - w) / 2, getHeight() / 2);
        } else {
            double esc = Math.min((double) getWidth() / imagen.getWidth(), (double) getHeight() / imagen.getHeight());
            int w = (int) (imagen.getWidth() * esc);
            int h = (int) (imagen.getHeight() * esc);
            g2.drawImage(imagen, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
        }
        g2.dispose();
    }
}
