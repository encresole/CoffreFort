package view.composants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JButton;
import javax.swing.Timer;

/**
 * Bouton en forme de pilule, avec une icône facultative. Il s'éclaire doucement au survol,
 * se tasse légèrement quand on clique et peut afficher un indicateur de chargement.
 */
public class Bouton extends JButton {
	private static final long serialVersionUID = 1L;

	/**
	 * Les apparences possibles d'un bouton.
	 */
	public enum Style {
		/** Plein, dans la couleur d'accent (action principale). */
		PRINCIPAL,
		/** Pilule sombre (comme « Inviter un membre » dans la vidéo de référence). */
		SOMBRE,
		/** Pilule blanche translucide. */
		CLAIR,
		/** Juste le texte, un fond apparaît au survol. */
		FANTOME,
		/** Rouge, pour les actions dangereuses (supprimer, se déconnecter). */
		DANGER
	}

	private Style style;
	private final String icone;
	private final ValeurAnimee survol = new ValeurAnimee(this, 0, 180);
	private final ValeurAnimee appui = new ValeurAnimee(this, 0, 120);
	private boolean chargement = false;
	private double rotation = 0;
	private Timer timerChargement;
	private int hauteur = 38;

	/**
	 * @param texte le texte du bouton (peut être vide pour un bouton icône seule)
	 * @param icone le type d'icône ({@link Icone}), ou null
	 * @param style l'apparence du bouton
	 */
	public Bouton(String texte, String icone, Style style) {
		super(texte);
		this.icone = icone;
		this.style = style;
		setFont(Theme.moyen(13.5f));
		setContentAreaFilled(false);
		setBorderPainted(false);
		setFocusPainted(false);
		setOpaque(false);
		setRolloverEnabled(true);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				if (isEnabled()) survol.vers(1);
			}

			@Override
			public void mouseExited(MouseEvent e) {
				survol.vers(0);
				appui.vers(0);
			}

			@Override
			public void mousePressed(MouseEvent e) {
				if (isEnabled()) appui.vers(1);
			}

			@Override
			public void mouseReleased(MouseEvent e) {
				appui.vers(0);
			}
		});
	}

	/**
	 * @param nouveau la nouvelle apparence
	 */
	public void setStyle(Style nouveau) {
		style = nouveau;
		repaint();
	}

	/**
	 * @param h la hauteur du bouton en pixels (38 par défaut)
	 */
	public void setHauteur(int h) {
		hauteur = h;
		revalidate();
	}

	/**
	 * Affiche (ou retire) un petit cercle qui tourne à la place de l'icône, et bloque le bouton.
	 * @param oui true pendant une attente (réponse du serveur)
	 */
	public void setChargement(boolean oui) {
		if (chargement == oui) return;
		chargement = oui;
		setEnabled(!oui);
		if (oui) {
			timerChargement = new Timer(16, e -> {
				rotation += 9;
				repaint();
			});
			timerChargement.start();
		} else if (timerChargement != null) {
			timerChargement.stop();
		}
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		FontMetrics fm = getFontMetrics(getFont());
		int largeur = getText().isEmpty() ? hauteur : fm.stringWidth(getText()) + 36;
		if (icone != null && !getText().isEmpty()) largeur += 24;
		return new Dimension(largeur, hauteur);
	}

	@Override
	public Dimension getMaximumSize() {
		return getPreferredSize();
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int w = getWidth();
		int h = getHeight();
		double s = survol.get();

		// Le bouton se tasse de 3 % quand on appuie
		double echelle = 1 - 0.03 * appui.get();
		g2.translate(w / 2.0, h / 2.0);
		g2.scale(echelle, echelle);
		g2.translate(-w / 2.0, -h / 2.0);
		if (!isEnabled() && !chargement) g2.setComposite(java.awt.AlphaComposite.SrcOver.derive(0.45f));

		RoundRectangle2D forme = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, h, h);
		Color texte;
		switch (style) {
		case PRINCIPAL:
			g2.setPaint(new GradientPaint(0, 0, Theme.melange(Theme.accentClair(), Color.WHITE, 0.08 * s), 0, h,
					Theme.melange(Theme.accent(), Color.WHITE, 0.08 * s)));
			g2.fill(forme);
			g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 110), 0, h / 2f, new Color(255, 255, 255, 0)));
			g2.draw(forme);
			texte = Color.WHITE;
			break;
		case SOMBRE:
			g2.setColor(Theme.melange(Theme.PILULE_SOMBRE, new Color(0x4A2E26), s * 0.6));
			g2.fill(forme);
			texte = Color.WHITE;
			break;
		case CLAIR:
			g2.setColor(new Color(255, 255, 255, (int) (150 + 70 * s)));
			g2.fill(forme);
			g2.setColor(new Color(255, 255, 255, 200));
			g2.setStroke(new BasicStroke(1f));
			g2.draw(forme);
			texte = Theme.ENCRE;
			break;
		case DANGER:
			g2.setColor(Theme.alpha(Theme.DANGER, (int) (30 + 40 * s)));
			g2.fill(forme);
			texte = Theme.melange(Theme.DANGER, Color.BLACK, 0.15);
			break;
		default:
			g2.setColor(Theme.alpha(getForeground(), (int) (28 * s)));
			g2.fill(forme);
			texte = getForeground();
			break;
		}

		FontMetrics fm = g2.getFontMetrics(getFont());
		g2.setFont(getFont());
		int largeurTexte = getText().isEmpty() ? 0 : fm.stringWidth(getText());
		int largeurIcone = (icone != null || chargement) ? 16 : 0;
		int ecart = (largeurIcone > 0 && largeurTexte > 0) ? 8 : 0;
		int x = (w - largeurTexte - largeurIcone - ecart) / 2;
		if (chargement) {
			g2.setColor(Theme.alpha(texte, 230));
			g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.draw(new Arc2D.Double(x + 1, h / 2.0 - 7, 14, 14, -rotation, 260, Arc2D.OPEN));
		} else if (icone != null) {
			new Icone(icone, 16, texte).paintIcon(this, g2, x, (h - 16) / 2);
		}
		if (largeurTexte > 0) {
			g2.setColor(texte);
			g2.drawString(getText(), x + largeurIcone + ecart, (h - fm.getHeight()) / 2 + fm.getAscent());
		}
		g2.dispose();
	}
}
