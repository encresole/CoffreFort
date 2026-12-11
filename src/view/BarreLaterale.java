package view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import view.composants.Avatar;
import view.composants.Bouton;
import view.composants.Icone;
import view.composants.Theme;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Barre de navigation sur le côté, en verre teinté de la couleur d'accent.
 * Une pastille blanche glisse jusqu'à l'onglet choisi. En bas, l'utilisateur
 * (cliquer ouvre le profil) et le bouton de déconnexion.
 */
class BarreLaterale extends Verre {
	private static final long serialVersionUID = 1L;

	private final Map<String, Onglet> onglets = new LinkedHashMap<String, Onglet>();
	private final JPanel liste = new JPanel();
	private final ValeurAnimee pastilleY = new ValeurAnimee(this, -1, 380);
	private final ValeurAnimee pastilleH = new ValeurAnimee(this, 0, 380);
	private final Avatar avatar = new Avatar("?", 36);
	private final JComponent carteUtilisateur;
	private String nom = "";
	private String detail = "";
	private String choisi;
	private Consumer<String> action;

	/**
	 * @param deconnexion ce qu'il faut faire quand on clique sur « Se déconnecter »
	 */
	BarreLaterale(Runnable deconnexion) {
		super(Style.LATERAL, 24, 10, new BorderLayout());
		liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
		liste.setOpaque(false);
		liste.add(new Marque());
		liste.add(espace(18));
		section("PRINCIPAL");
		onglet("accueil", "Accueil", Icone.MAISON);
		onglet("fichiers", "Mes fichiers", Icone.DOSSIER);
		onglet("partages", "Partagés avec moi", Icone.PARTAGE);
		liste.add(espace(14));
		section("PRIVÉ");
		onglet("photos", "Photos masquées", Icone.CADENAS);
		liste.add(espace(14));
		section("COMPTE");
		onglet("profil", "Profil et apparence", Icone.PROFIL);
		add(liste, BorderLayout.NORTH);

		// Carte de l'utilisateur, en bas
		carteUtilisateur = new JPanel(new BorderLayout(10, 0)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				Theme.lisse(g2);
				g2.setColor(new Color(255, 255, 255, 34));
				g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 18, 18));
				g2.setColor(new Color(255, 255, 255, 50));
				g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 18, 18));
				g2.setFont(Theme.moyen(13f));
				g2.setColor(Color.WHITE);
				int x = avatar.getWidth() + 22;
				g2.drawString(nom, x, 26);
				g2.setFont(Theme.texte(11.5f));
				g2.setColor(new Color(255, 255, 255, 170));
				g2.drawString(detail, x, 43);
				g2.dispose();
			}
		};
		carteUtilisateur.setOpaque(false);
		carteUtilisateur.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 8));
		carteUtilisateur.add(avatar, BorderLayout.WEST);
		Bouton sortir = new Bouton("", Icone.SORTIE, Bouton.Style.FANTOME);
		sortir.setForeground(Color.WHITE);
		sortir.setHauteur(34);
		sortir.setToolTipText("Se déconnecter");
		sortir.addActionListener(e -> deconnexion.run());
		carteUtilisateur.add(sortir, BorderLayout.EAST);
		carteUtilisateur.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		carteUtilisateur.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (action != null) action.accept("profil");
			}
		});
		add(carteUtilisateur, BorderLayout.SOUTH);
	}

	/**
	 * @param hauteur la hauteur de l'espace
	 * @return un espace vertical vide
	 */
	private static JComponent espace(int hauteur) {
		JPanel vide = new JPanel();
		vide.setOpaque(false);
		vide.setPreferredSize(new Dimension(10, hauteur));
		vide.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
		return vide;
	}

	/**
	 * Ajoute un titre de section (petites majuscules espacées).
	 * @param titre le titre
	 */
	private void section(String titre) {
		JComponent label = new JComponent() {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				Theme.lisse(g2);
				g2.setFont(Theme.etiquette(10f));
				g2.setColor(new Color(255, 255, 255, 130));
				g2.drawString(titre, 14, 16);
				g2.dispose();
			}
		};
		label.setPreferredSize(new Dimension(10, 24));
		label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
		liste.add(label);
	}

	/**
	 * Ajoute un onglet.
	 * @param cle le nom de la page
	 * @param libelle le texte affiché
	 * @param icone l'icône
	 */
	private void onglet(String cle, String libelle, String icone) {
		Onglet o = new Onglet(cle, libelle, icone);
		onglets.put(cle, o);
		liste.add(o);
	}

	/**
	 * @param action appelée avec le nom de la page quand on clique sur un onglet
	 */
	void setAction(Consumer<String> action) {
		this.action = action;
	}

	/**
	 * Sélectionne un onglet : la pastille glisse jusqu'à lui.
	 * @param cle le nom de la page
	 */
	void choisir(String cle) {
		choisi = cle;
		Onglet o = onglets.get(cle);
		if (o == null) return;
		Rectangle r = SwingUtilities.convertRectangle(o.getParent(), o.getBounds(), this);
		if (pastilleY.get() < 0 || r.height == 0) {
			// Première fois : pas d'animation, la pastille apparaît directement
			SwingUtilities.invokeLater(() -> {
				Rectangle r2 = SwingUtilities.convertRectangle(o.getParent(), o.getBounds(), this);
				pastilleY.fixe(r2.y);
				pastilleH.fixe(r2.height);
			});
		} else {
			pastilleY.vers(r.y);
			pastilleH.vers(r.height);
		}
		for (Onglet autre : onglets.values()) autre.repaint();
	}

	/**
	 * @param cle le nom de la page
	 * @param nombre le nombre à afficher dans une pastille (0 pour rien)
	 */
	void setCompteur(String cle, int nombre) {
		Onglet o = onglets.get(cle);
		if (o != null) {
			o.compteur = nombre;
			o.repaint();
		}
	}

	/**
	 * @param user le nom de l'utilisateur
	 * @param photo sa photo de profil, ou null
	 */
	void setUtilisateur(String user, Image photo) {
		nom = user;
		avatar.setNom(user);
		avatar.setPhoto(photo);
		carteUtilisateur.repaint();
	}

	/**
	 * @param texte la ligne sous le nom (par exemple l'espace utilisé)
	 */
	void setDetail(String texte) {
		detail = texte;
		carteUtilisateur.repaint();
	}

	@Override
	public void doLayout() {
		super.doLayout();
		if (choisi != null) {
			Onglet o = onglets.get(choisi);
			Rectangle r = SwingUtilities.convertRectangle(o.getParent(), o.getBounds(), this);
			if (pastilleY.get() >= 0 && Math.abs(pastilleY.cible() - r.y) > 1 && !pastilleEnMouvement()) pastilleY.fixe(r.y);
		}
	}

	/**
	 * @return true si la pastille n'est pas encore arrivée sur l'onglet choisi
	 */
	private boolean pastilleEnMouvement() {
		return Math.abs(pastilleY.get() - pastilleY.cible()) > 0.5;
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		if (pastilleY.get() < 0) return;
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		int x = getMarge() + 10;
		int w = getWidth() - 2 * x;
		RoundRectangle2D pastille = new RoundRectangle2D.Double(x, pastilleY.get() + 2, w, pastilleH.get() - 4, 14, 14);
		g2.setColor(new Color(0, 0, 0, 30));
		g2.fill(new RoundRectangle2D.Double(x, pastilleY.get() + 4, w, pastilleH.get() - 4, 14, 14));
		g2.setColor(new Color(255, 255, 255, 240));
		g2.fill(pastille);
		g2.dispose();
	}

	/**
	 * Le logo et le nom de l'application, en haut de la barre.
	 */
	private static class Marque extends JComponent {
		private static final long serialVersionUID = 1L;

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(200, 46);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 46);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setColor(Color.WHITE);
			g2.fill(new RoundRectangle2D.Double(10, 5, 36, 36, 12, 12));
			g2.setColor(Theme.accent());
			g2.setStroke(new BasicStroke(2.6f));
			g2.draw(new Ellipse2D.Double(19, 14, 18, 18));
			g2.fill(new Ellipse2D.Double(25, 20, 6, 6));
			g2.setFont(Theme.titre(15f));
			g2.setColor(Color.WHITE);
			g2.drawString("Coffre-fort", 56, 21);
			g2.setFont(Theme.texte(11.5f));
			g2.setColor(new Color(255, 255, 255, 160));
			g2.drawString("Chiffré de bout en bout", 56, 37);
			g2.dispose();
		}
	}

	/**
	 * Un onglet : icône et texte, blanc sur la barre, foncé quand il est sous la pastille.
	 */
	private class Onglet extends JComponent {
		private static final long serialVersionUID = 1L;
		final String cle;
		final String libelle;
		final String icone;
		final ValeurAnimee survol = new ValeurAnimee(this, 0, 160);
		int compteur = 0;

		/**
		 * @param cle le nom de la page
		 * @param libelle le texte
		 * @param icone l'icône
		 */
		Onglet(String cle, String libelle, String icone) {
			this.cle = cle;
			this.libelle = libelle;
			this.icone = icone;
			setOpaque(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					survol.vers(1);
				}

				@Override
				public void mouseExited(MouseEvent e) {
					survol.vers(0);
				}

				@Override
				public void mousePressed(MouseEvent e) {
					if (action != null) action.accept(Onglet.this.cle);
				}
			});
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(200, 40);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 40);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			// Proximité de la pastille : le texte passe du blanc au foncé quand elle arrive
			double centre = getY() + getHeight() / 2.0;
			double pastilleCentre = pastilleY.get() + pastilleH.get() / 2.0 - getParent().getY();
			double proche = pastilleY.get() < 0 ? 0 : Math.max(0, 1 - Math.abs(centre - pastilleCentre) / getHeight());
			if (survol.get() > 0.01 && proche < 0.5) {
				g2.setColor(new Color(255, 255, 255, (int) (28 * survol.get())));
				g2.fill(new RoundRectangle2D.Double(10, 2, getWidth() - 20, getHeight() - 4, 14, 14));
			}
			Color couleur = Theme.melange(new Color(255, 255, 255, 225), Theme.ENCRE, proche);
			new Icone(icone, 18, proche > 0.5 ? Theme.melange(couleur, Theme.accent(), 0.6) : couleur).paintIcon(this, g2, 24,
					(getHeight() - 18) / 2);
			g2.setFont(proche > 0.5 ? Theme.moyen(13.5f) : Theme.texte(13.5f));
			FontMetrics fm = g2.getFontMetrics();
			g2.setColor(couleur);
			g2.drawString(libelle, 54, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
			if (compteur > 0) {
				String texte = compteur > 9 ? "9+" : String.valueOf(compteur);
				g2.setFont(Theme.moyen(11f));
				FontMetrics fc = g2.getFontMetrics();
				int lw = Math.max(20, fc.stringWidth(texte) + 10);
				int x = getWidth() - lw - 22;
				g2.setColor(proche > 0.5 ? Theme.accent() : Color.WHITE);
				g2.fill(new RoundRectangle2D.Double(x, (getHeight() - 20) / 2.0, lw, 20, 20, 20));
				g2.setColor(proche > 0.5 ? Color.WHITE : Theme.accentFonce());
				g2.drawString(texte, x + (lw - fc.stringWidth(texte)) / 2, (getHeight() - fc.getHeight()) / 2 + fc.getAscent());
			}
			g2.dispose();
		}
	}
}
