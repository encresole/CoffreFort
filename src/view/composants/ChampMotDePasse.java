package view.composants;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JPasswordField;

/**
 * Champ de mot de passe avec le même style que {@link ChampTexte}, et un œil à droite
 * pour afficher ou cacher ce qui est tapé.
 */
public class ChampMotDePasse extends JPasswordField {
	private static final long serialVersionUID = 1L;

	private final String indice;
	private final ValeurAnimee focus = new ValeurAnimee(this, 0, 200);
	private final char masque;
	private boolean visible = false;

	/**
	 * @param indice le texte affiché en gris quand le champ est vide
	 */
	public ChampMotDePasse(String indice) {
		this.indice = indice;
		this.masque = '•';
		setEchoChar(masque);
		ChampTexte.prepare(this, true, true, focus);

		// Un clic sur l'œil (à droite) affiche ou cache le mot de passe
		addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getX() > getWidth() - 40) {
					visible = !visible;
					setEchoChar(visible ? (char) 0 : masque);
					repaint();
				}
			}
		});
		addMouseMotionListener(new MouseAdapter() {
			@Override
			public void mouseMoved(MouseEvent e) {
				setCursor(Cursor.getPredefinedCursor(e.getX() > getWidth() - 40 ? Cursor.HAND_CURSOR : Cursor.TEXT_CURSOR));
			}
		});
	}

	/**
	 * @return le mot de passe tapé, sous forme de texte
	 */
	public String texte() {
		return new String(getPassword());
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(Math.max(super.getPreferredSize().width, 260), 44);
	}

	@Override
	protected void paintComponent(Graphics g) {
		ChampTexte.peindreFond((Graphics2D) g, this, focus.get(), Icone.CADENAS);
		super.paintComponent(g);
		ChampTexte.peindreIndice((Graphics2D) g, this, indice);
		new Icone(visible ? Icone.OEIL_BARRE : Icone.OEIL, 17, Theme.ENCRE_PALE).paintIcon(this, g, getWidth() - 32,
				(getHeight() - 17) / 2);
	}
}
