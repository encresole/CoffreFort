package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import view.composants.GrilleSouple;
import view.composants.Apparition;
import view.composants.Bouton;
import view.composants.Effets;
import view.composants.Fond;
import view.composants.Icone;
import view.composants.Theme;
import view.composants.TitreMixte;

/**
 * Première page du client : le logo, un grand titre à la manière d'apple.com,
 * les protections utilisées, et le choix entre se connecter et créer un compte.
 * Les éléments apparaissent l'un après l'autre.
 */
public class FenetrePrincipale extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Apparition[] elements;

	/**
	 * @param viewManager la fenêtre du client
	 */
	public FenetrePrincipale(ViewManager viewManager) {
		super(new GrilleSouple());
		setOpaque(false);

		JLabel surtitre = TitreMixte.label("COFFRE-FORT NUMÉRIQUE", Theme.etiquette(12f), Theme.alpha(Theme.accentClair(), 230));
		TitreMixte titre = new TitreMixte("Vos fichiers.\n*Rien qu'à vous.*", 66f, Color.WHITE);
		JLabel sousTitre = TitreMixte.label(
				"<html><div style='text-align:center;width:470px'>Chaque fichier est chiffré sur votre ordinateur avant de partir. "
						+ "Le serveur ne voit que des octets illisibles, et n'a aucune clé pour les ouvrir.</div></html>",
				Theme.texte(17f), new Color(255, 255, 255, 175));

		JPanel badges = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
		badges.setOpaque(false);
		badges.add(new Badge(Icone.CADENAS, "AES-256-GCM"));
		badges.add(new Badge(Icone.BOUCLIER, "TLS 1.3"));
		badges.add(new Badge(Icone.PARTAGE, "Partage RSA-2048"));

		Bouton connexion = new Bouton("Se connecter", Icone.FLECHE, Bouton.Style.PRINCIPAL);
		Bouton creation = new Bouton("Créer un compte", null, Bouton.Style.CLAIR);
		connexion.setHauteur(46);
		creation.setHauteur(46);
		connexion.addActionListener(e -> viewManager.showConnexion());
		creation.addActionListener(e -> viewManager.showCreationCompte());
		JPanel boutons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
		boutons.setOpaque(false);
		boutons.add(connexion);
		boutons.add(creation);

		elements = new Apparition[] { new Apparition(new Logo(), 20), new Apparition(centre(surtitre), 20),
				new Apparition(centre(titre), 26), new Apparition(centre(sousTitre), 22), new Apparition(badges, 18),
				new Apparition(boutons, 18) };
		int[] espaces = { 0, 26, 8, 18, 24, 34 };
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.gridx = 0;
		for (int i = 0; i < elements.length; i++) {
			gbc.gridy = i;
			gbc.insets = new Insets(espaces[i], 0, 0, 0);
			add(elements[i], gbc);
		}
		gbc.gridy = elements.length;
		gbc.insets = new Insets(0, 0, 40, 0);
		add(new JLabel(" "), gbc);
	}

	/**
	 * @param composant un composant
	 * @return le composant centré dans un panneau transparent
	 */
	private static JComponent centre(JComponent composant) {
		JPanel panneau = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
		panneau.setOpaque(false);
		panneau.add(composant);
		return panneau;
	}

	/**
	 * Fait apparaître les éléments de la page en cascade.
	 */
	public void apparaitre() {
		Apparition.cascade(110, elements);
	}

	/**
	 * Le logo : une tuile blanche avec deux anneaux de la couleur d'accent et un halo qui pulse.
	 */
	private static class Logo extends JComponent {
		private static final long serialVersionUID = 1L;

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(110, 110);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			double phase = Fond.get() != null ? Fond.get().getPhase() : 0;
			double pulse = 0.5 + 0.5 * Math.sin(phase * 1.6);
			int x = 23;
			int y = 23;
			int c = 64;
			// Halo lumineux qui respire
			for (int i = 3; i >= 1; i--) {
				g2.setColor(Theme.alpha(Theme.accent(), (int) ((18 + 14 * pulse) / i)));
				int d = (int) (i * 9 + pulse * 4);
				g2.fill(new RoundRectangle2D.Double(x - d, y - d, c + 2 * d, c + 2 * d, 26 + 2 * d, 26 + 2 * d));
			}
			Effets.ombre(g2, new java.awt.Rectangle(x, y, c, c), 20, 12, 6, 90);
			g2.setPaint(new java.awt.GradientPaint(0, y, Color.WHITE, 0, y + c, new Color(0xF4ECE8)));
			g2.fill(new RoundRectangle2D.Double(x, y, c, c, 22, 22));
			g2.setColor(Theme.accent());
			g2.setStroke(new BasicStroke(4.5f));
			g2.draw(new Ellipse2D.Double(x + 18, y + 18, 28, 28));
			g2.fill(new Ellipse2D.Double(x + 27, y + 27, 10, 10));
			g2.dispose();
			repaint(40);
		}
	}

	/**
	 * Petite pilule en verre sombre avec une icône et un texte.
	 */
	private static class Badge extends JLabel {
		private static final long serialVersionUID = 1L;

		/**
		 * @param icone le type d'icône
		 * @param texte le texte
		 */
		Badge(String icone, String texte) {
			super(texte, new Icone(icone, 15, new Color(255, 255, 255, 210)), JLabel.LEFT);
			setFont(Theme.moyen(12.5f));
			setForeground(new Color(255, 255, 255, 215));
			setIconTextGap(8);
			setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 14, 8, 16));
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setColor(new Color(255, 255, 255, 22));
			g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
			g2.setColor(new Color(255, 255, 255, 45));
			g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
			g2.dispose();
			super.paintComponent(g);
		}
	}
}
