package view;

import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Paints themed buttons explicitly instead of relying on the native macOS
 * Aqua button UI, which ignores custom background colours and can leave
 * unreadable white text on light surfaces.
 *
 * The UI draws the background, border, label and focus ring itself, and
 * selects colours for normal, hover, pressed and disabled states.
 */
public final class UiButtonUI extends BasicButtonUI {
    private Color background;
    private Color hoverBackground;
    private Color pressedBackground;
    private Color foreground;
    private Color borderColor;
    private boolean showBorder;
    private int arc = 8;

    public UiButtonUI(Color background, Color hoverBackground, Color pressedBackground,
                      Color foreground, Color borderColor, boolean showBorder, int arc) {
        this.background = background;
        this.hoverBackground = hoverBackground;
        this.pressedBackground = pressedBackground;
        this.foreground = foreground;
        this.borderColor = borderColor;
        this.showBorder = showBorder;
        this.arc = arc;
    }

    public void setPalette(Color background, Color hoverBackground, Color pressedBackground,
                           Color foreground, Color borderColor) {
        this.background = background;
        this.hoverBackground = hoverBackground;
        this.pressedBackground = pressedBackground;
        this.foreground = foreground;
        this.borderColor = borderColor;
    }

    @Override
    public void paint(Graphics graphics, JComponent component) {
        JButton button = (JButton) component;
        ButtonModel model = button.getModel();
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int width = button.getWidth();
        int height = button.getHeight();
        int paintedWidth = Math.max(1, width - 1);
        int paintedHeight = Math.max(1, height - 1);

        Color fill;
        Color text;
        Color outline;
        if (!button.isEnabled()) {
            fill = blend(background, Color.WHITE, 0.65);
            text = new Color(0x5E6B5E);
            outline = UiTheme.BORDER;
        } else if (model.isPressed() && model.isArmed()) {
            fill = pressedBackground;
            text = foreground;
            outline = borderColor;
        } else if (model.isRollover()) {
            fill = hoverBackground;
            text = foreground;
            outline = borderColor;
        } else {
            fill = background;
            text = foreground;
            outline = borderColor;
        }

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, paintedWidth, paintedHeight, arc, arc);
        if (showBorder && outline != null) {
            g2.setColor(outline);
            g2.drawRoundRect(0, 0, paintedWidth, paintedHeight, arc, arc);
        }

        String label = button.getText();
        if (label != null && !label.isEmpty()) {
            g2.setFont(button.getFont());
            FontMetrics metrics = g2.getFontMetrics();
            int leftInset = button.getInsets().left;
            int rightInset = button.getInsets().right;
            int textX;
            int alignment = button.getHorizontalAlignment();
            if (alignment == SwingConstants.LEFT || alignment == SwingConstants.LEADING) {
                textX = leftInset;
            } else if (alignment == SwingConstants.RIGHT || alignment == SwingConstants.TRAILING) {
                textX = width - rightInset - metrics.stringWidth(label);
            } else {
                textX = (width - metrics.stringWidth(label)) / 2;
            }
            int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.setColor(text);
            g2.drawString(label, textX, textY);
        }

        if (button.isFocusOwner() && button.isEnabled()) {
            g2.setColor(new Color(text.getRed(), text.getGreen(), text.getBlue(), 150));
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, new float[]{3f, 3f}, 0f));
            int inset = 3;
            g2.drawRoundRect(inset, inset, width - inset * 2 - 1, height - inset * 2 - 1,
                    Math.max(1, arc - 3), Math.max(1, arc - 3));
        }
        g2.dispose();
    }

    private static Color blend(Color first, Color second, double amount) {
        double keep = 1.0 - amount;
        int red = (int) Math.round(first.getRed() * keep + second.getRed() * amount);
        int green = (int) Math.round(first.getGreen() * keep + second.getGreen() * amount);
        int blue = (int) Math.round(first.getBlue() * keep + second.getBlue() * amount);
        return new Color(red, green, blue);
    }
}
