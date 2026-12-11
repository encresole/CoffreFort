package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import model.Configs;
import view.composants.GrilleSouple;
import view.composants.Anneau;
import view.composants.Apparition;
import view.composants.Bouton;
import view.composants.Defilement;
import view.composants.GrilleFichiers;
import view.composants.Icone;
import view.composants.Theme;
import view.composants.TitreMixte;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Tableau de bord : salutation selon l'heure, grande carte de couleur avec l'anneau de
 * l'espace utilisé (les personnes qui vous partagent des fichiers tournent autour),
 * activité récente, chiffres clés qui « comptent » jusqu'à leur valeur, et fichiers récents.
 */
class PageAccueil extends JPanel {
	private static final long serialVersionUID = 1L;

	private final Espace espace;
	private final TitreMixte salutation = new TitreMixte("Bonjour", 30f, Theme.ENCRE);
	private final Anneau anneau = new Anneau(176, true, "UTILISÉS");
	private final JLabel resumeHero = TitreMixte.label("", Theme.texte(14f), new Color(255, 255, 255, 215));
	private final CarteStat statFichiers = new CarteStat(Icone.DOSSIER, "Fichiers chiffrés", new Color(0x3B82F6));
	private final CarteStat statPartages = new CarteStat(Icone.PARTAGE, "Partagés avec moi", new Color(0x8B5CF6));
	private final CarteStat statPhotos = new CarteStat(Icone.CADENAS, "Photos masquées", new Color(0xF2994A));
	private final CarteStat statLibre = new CarteStat(Icone.BOUCLIER, "Mo encore libres", new Color(0x22A06B));
	private final JPanel listeActivite = new JPanel();
	private final GrilleFichiers recents = new GrilleFichiers(false);
	private final JPanel videRecents;
	private final Apparition[] blocs;

	/**
	 * @param espace l'espace personnel
	 */
	PageAccueil(Espace espace) {
		super(new BorderLayout());
		this.espace = espace;
		setOpaque(false);

		Bouton importer = Espace.boutonSombre("Importer", Icone.PLUS);
		importer.addActionListener(e -> espace.importer(false));
		add(espace.entete(salutation, date(), importer), BorderLayout.NORTH);

		JPanel contenu = new JPanel(new GrilleSouple());
		contenu.setOpaque(false);
		contenu.setBorder(BorderFactory.createEmptyBorder(4, 4, 10, 10));
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.fill = GridBagConstraints.BOTH;

		// Ligne 1 : la grande carte + l'activité
		JPanel ligne1 = new JPanel(new GrilleSouple());
		ligne1.setOpaque(false);
		GridBagConstraints g1 = new GridBagConstraints();
		g1.fill = GridBagConstraints.BOTH;
		g1.weighty = 1;
		g1.weightx = 2.1;
		ligne1.add(hero(), g1);
		g1.weightx = 1;
		ligne1.add(activite(), g1);

		// Ligne 2 : les chiffres clés
		JPanel ligne2 = new JPanel(new GridLayout(1, 4, 0, 0));
		ligne2.setOpaque(false);
		ligne2.add(statFichiers);
		ligne2.add(statPartages);
		ligne2.add(statPhotos);
		ligne2.add(statLibre);
		statPartages.setAction(() -> espace.aller("partages"));
		statPhotos.setAction(() -> espace.aller("photos"));
		statFichiers.setAction(() -> espace.aller("fichiers"));
		statLibre.setAction(() -> espace.aller("profil"));

		// Ligne 3 : les fichiers récents
		JPanel ligne3 = new JPanel(new BorderLayout(0, 6));
		ligne3.setOpaque(false);
		JPanel titreRecents = new JPanel(new BorderLayout());
		titreRecents.setOpaque(false);
		titreRecents.setBorder(BorderFactory.createEmptyBorder(14, 10, 0, 6));
		titreRecents.add(TitreMixte.label("Fichiers récents", Theme.titre(18f), Theme.ENCRE), BorderLayout.WEST);
		Bouton toutVoir = new Bouton("Tout voir", Icone.FLECHE, Bouton.Style.FANTOME);
		toutVoir.setForeground(Theme.ENCRE);
		toutVoir.setHauteur(32);
		toutVoir.addActionListener(e -> espace.aller("fichiers"));
		titreRecents.add(toutVoir, BorderLayout.EAST);
		ligne3.add(titreRecents, BorderLayout.NORTH);
		JPanel zoneGrille = new JPanel(new BorderLayout());
		zoneGrille.setOpaque(false);
		zoneGrille.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 6));
		zoneGrille.add(recents, BorderLayout.CENTER);
		videRecents = Vide.creer(Icone.IMPORTER, "Votre coffre est vide",
				"Importez un fichier ou glissez-le ici : il sera chiffré avant de quitter votre ordinateur.");
		zoneGrille.add(videRecents, BorderLayout.SOUTH);
		ligne3.add(zoneGrille, BorderLayout.CENTER);
		recents.setActionOuvrir(espace::ouvrirFichier);

		blocs = new Apparition[] { new Apparition(ligne1, 24), new Apparition(ligne2, 24), new Apparition(ligne3, 24) };
		gbc.gridx = 0;
		gbc.weightx = 1;
		for (int i = 0; i < blocs.length; i++) {
			gbc.gridy = i;
			contenu.add(blocs[i], gbc);
		}
		gbc.gridy = blocs.length;
		gbc.weighty = 1;
		JPanel bourrage = new JPanel();
		bourrage.setOpaque(false);
		contenu.add(bourrage, gbc);

		add(new Defilement(contenu), BorderLayout.CENTER);
	}

	/**
	 * @return la date du jour, par exemple « jeudi 11 décembre »
	 */
	private static String date() {
		String jour = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH));
		return Character.toUpperCase(jour.charAt(0)) + jour.substring(1) + " · tout est chiffré de bout en bout";
	}

	/**
	 * @return la grande carte de couleur (titre, résumé, boutons, anneau)
	 */
	private JComponent hero() {
		Verre carte = new Verre(Verre.Style.ACCENT, 26, 22, new BorderLayout(20, 0));
		JPanel gauche = new JPanel();
		gauche.setOpaque(false);
		gauche.setLayout(new BoxLayout(gauche, BoxLayout.Y_AXIS));

		JLabel badge = new JLabel("Chiffrement AES-256 actif") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void paintComponent(Graphics g) {
				Graphics2D g2 = (Graphics2D) g.create();
				Theme.lisse(g2);
				g2.setColor(new Color(255, 255, 255, 50));
				g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
				g2.setColor(new Color(0x7CF2B0));
				g2.fill(new Ellipse2D.Double(11, getHeight() / 2.0 - 3.5, 7, 7));
				g2.dispose();
				super.paintComponent(g);
			}
		};
		badge.setFont(Theme.moyen(11.5f));
		badge.setForeground(Color.WHITE);
		badge.setBorder(BorderFactory.createEmptyBorder(5, 25, 5, 12));
		gauche.add(aGauche(badge));
		gauche.add(espaceV(14));
		gauche.add(aGauche(new TitreMixte("Votre coffre est\n*bien gardé.*", 34f, Color.WHITE)));
		gauche.add(espaceV(10));
		gauche.add(aGauche(resumeHero));
		gauche.add(espaceV(18));

		JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		boutons.setOpaque(false);
		Bouton importer = new Bouton("Importer un fichier", Icone.IMPORTER, Bouton.Style.CLAIR);
		importer.addActionListener(e -> espace.importer(false));
		Bouton partager = new Bouton("Partager", Icone.PARTAGE, Bouton.Style.FANTOME);
		partager.setForeground(Color.WHITE);
		partager.addActionListener(e -> espace.partager(null, null));
		boutons.add(importer);
		boutons.add(Box.ecart(8));
		boutons.add(partager);
		gauche.add(aGauche(boutons));
		carte.add(gauche, BorderLayout.CENTER);

		JPanel droite = new JPanel(new GrilleSouple());
		droite.setOpaque(false);
		droite.add(anneau);
		carte.add(droite, BorderLayout.EAST);
		return carte;
	}

	/**
	 * @return la carte « Activité récente »
	 */
	private JComponent activite() {
		Verre carte = new Verre(Verre.Style.CARTE, 22, 14, new BorderLayout(0, 10));
		JPanel titre = new JPanel(new BorderLayout(8, 0));
		titre.setOpaque(false);
		titre.add(new JLabel(new Icone(Icone.HORLOGE, 18, Theme.accent())), BorderLayout.WEST);
		titre.add(TitreMixte.label("Activité récente", Theme.titre(16f), Theme.ENCRE), BorderLayout.CENTER);
		carte.add(titre, BorderLayout.NORTH);
		listeActivite.setLayout(new BoxLayout(listeActivite, BoxLayout.Y_AXIS));
		listeActivite.setOpaque(false);
		carte.add(listeActivite, BorderLayout.CENTER);
		carte.setPreferredSize(new Dimension(280, 300));
		return carte;
	}

	/**
	 * Prépare la page pour un utilisateur qui vient de se connecter.
	 */
	void ouvrir() {
		maj();
		majActivite();
		Apparition.cascade(120, blocs);
	}

	/**
	 * Met à jour les chiffres, l'anneau et les fichiers récents.
	 */
	void maj() {
		String user = espace.getUser();
		if (user == null) return;
		int heure = LocalTime.now().getHour();
		String bonjour = heure < 5 || heure >= 18 ? "Bonsoir" : (heure < 12 ? "Bonjour" : "Bon après-midi");
		salutation.setTexte(bonjour + ", *" + user + "*");

		List<String> visibles = espace.getFichiersVisibles();
		int masques = espace.getFichiers().size() - visibles.size();
		int partages = espace.getFichiersPartages().size();
		double fraction = espace.getMax() == 0 ? 0 : espace.getUtilise() / (double) espace.getMax();
		anneau.setValeur(fraction);
		anneau.setOrbite(espace.getAuteursPartages());
		resumeHero.setText("<html><div style='width:330px'>" + visibles.size() + " fichier" + (visibles.size() > 1 ? "s" : "")
				+ " chiffré" + (visibles.size() > 1 ? "s" : "") + " sur votre poste avant l'envoi. "
				+ "Le serveur ne garde que des octets illisibles.</div></html>");

		statFichiers.setValeur(visibles.size() - partages);
		statPartages.setValeur(partages);
		statPhotos.setValeur(masques);
		statLibre.setValeur((int) Math.max(0, (espace.getMax() - espace.getUtilise()) / 1048576));

		List<String> derniers = new ArrayList<String>(visibles);
		recents.setFichiers(derniers.subList(0, Math.min(8, derniers.size())));
		recents.setVisible(!derniers.isEmpty());
		videRecents.setVisible(derniers.isEmpty());
		revalidate();
	}

	/**
	 * Redessine la liste de l'activité récente.
	 */
	void majActivite() {
		listeActivite.removeAll();
		List<String[]> lignes = espace.getActivites();
		for (int i = 0; i < lignes.size(); i++) {
			listeActivite.add(new LigneActivite(lignes.get(i), i == 0));
		}
		listeActivite.revalidate();
		listeActivite.repaint();
	}

	/**
	 * @param composant un composant
	 * @return le composant aligné à gauche dans un BoxLayout vertical
	 */
	private static JComponent aGauche(JComponent composant) {
		JPanel ligne = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
		ligne.setOpaque(false);
		ligne.add(composant);
		ligne.setAlignmentX(LEFT_ALIGNMENT);
		ligne.setMaximumSize(new Dimension(Integer.MAX_VALUE, composant.getPreferredSize().height + 4));
		return ligne;
	}

	/**
	 * @param h la hauteur
	 * @return un espace vertical
	 */
	private static JComponent espaceV(int h) {
		return Box.ecartV(h);
	}

	/**
	 * Petits espaces vides pour les mises en page.
	 */
	static final class Box {
		private Box() {
		}

		/**
		 * @param largeur la largeur de l'espace
		 * @return un espace horizontal vide
		 */
		static JComponent ecart(int largeur) {
			JPanel vide = new JPanel();
			vide.setOpaque(false);
			vide.setPreferredSize(new Dimension(largeur, 1));
			return vide;
		}

		/**
		 * @param hauteur la hauteur de l'espace
		 * @return un espace vertical vide
		 */
		static JComponent ecartV(int hauteur) {
			JPanel vide = new JPanel();
			vide.setOpaque(false);
			vide.setPreferredSize(new Dimension(1, hauteur));
			vide.setMaximumSize(new Dimension(Integer.MAX_VALUE, hauteur));
			vide.setAlignmentX(LEFT_ALIGNMENT);
			return vide;
		}
	}

	/**
	 * Une ligne de l'activité : l'heure, un point sur une ligne de temps, le titre et le détail.
	 */
	private static class LigneActivite extends JComponent {
		private static final long serialVersionUID = 1L;
		private final String[] ligne;
		private final boolean premiere;

		/**
		 * @param ligne {heure, titre, détail}
		 * @param premiere true pour la plus récente (point de couleur)
		 */
		LigneActivite(String[] ligne, boolean premiere) {
			this.ligne = ligne;
			this.premiere = premiere;
			setToolTipText(ligne[2]);
		}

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
			g2.setFont(Theme.moyen(11.5f));
			g2.setColor(Theme.ENCRE_PALE);
			g2.drawString(ligne[0], 0, 17);
			g2.setColor(new Color(0x2A, 0x1B, 0x16, 25));
			g2.fillRect(49, 0, 2, getHeight());
			g2.setColor(premiere ? Theme.accent() : new Color(0xC9B8B0));
			g2.fill(new Ellipse2D.Double(45, 8, 10, 10));
			g2.setFont(Theme.moyen(12.5f));
			g2.setColor(Theme.ENCRE);
			g2.drawString(GrilleFichiers.coupe(g2, ligne[1], getWidth() - 70), 66, 17);
			g2.setFont(Theme.texte(11.5f));
			g2.setColor(Theme.ENCRE_DOUCE);
			g2.drawString(GrilleFichiers.coupe(g2, Configs.nomVisible(ligne[2]), getWidth() - 70), 66, 34);
			g2.dispose();
		}
	}

	/**
	 * Carte d'un chiffre clé : une pastille d'icône, un grand nombre qui compte jusqu'à sa valeur
	 * et une légende. Cliquable.
	 */
	private static class CarteStat extends Verre {
		private static final long serialVersionUID = 1L;
		private final ValeurAnimee nombre;
		private final String icone;
		private final String legende;
		private final Color couleur;
		private final ValeurAnimee survol;
		private Runnable action;

		/**
		 * @param icone l'icône
		 * @param legende le texte sous le nombre
		 * @param couleur la couleur de la pastille
		 */
		CarteStat(String icone, String legende, Color couleur) {
			super(Style.CARTE, 20, 0, null);
			this.icone = icone;
			this.legende = legende;
			this.couleur = couleur;
			this.nombre = new ValeurAnimee(this, 0, 900);
			this.survol = new ValeurAnimee(this, 0, 180);
			setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
			addMouseListener(new java.awt.event.MouseAdapter() {
				@Override
				public void mouseEntered(java.awt.event.MouseEvent e) {
					survol.vers(1);
				}

				@Override
				public void mouseExited(java.awt.event.MouseEvent e) {
					survol.vers(0);
				}

				@Override
				public void mouseClicked(java.awt.event.MouseEvent e) {
					if (action != null) action.run();
				}
			});
		}

		/**
		 * @param action appelée au clic sur la carte
		 */
		void setAction(Runnable action) {
			this.action = action;
		}

		/**
		 * @param valeur le nombre à afficher (il défile jusqu'à cette valeur)
		 */
		void setValeur(int valeur) {
			nombre.vers(valeur);
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(150, 132);
		}

		@Override
		protected void paintComponent(Graphics g) {
			super.paintComponent(g);
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			int x = getMarge() + 16;
			int y = getMarge() + 14;
			RoundRectangle2D pastille = new RoundRectangle2D.Double(x, y, 34, 34, 12, 12);
			g2.setPaint(new GradientPaint(x, y, Theme.melange(couleur, Color.WHITE, 0.25), x, y + 34, couleur));
			g2.fill(pastille);
			new Icone(icone, 18, Color.WHITE).paintIcon(this, g2, x + 8, y + 8);
			new Icone(Icone.FLECHE, 14, Theme.alpha(Theme.ENCRE, (int) (40 + 140 * survol.get())))
					.paintIcon(this, g2, getWidth() - getMarge() - 30 + (int) (4 * survol.get()), y + 10);
			g2.setFont(Theme.titre(28f));
			g2.setColor(Theme.ENCRE);
			FontMetrics fm = g2.getFontMetrics();
			g2.drawString(String.valueOf(Math.round(nombre.get())), x, y + 42 + fm.getAscent() - 6);
			g2.setFont(Theme.texte(12f));
			g2.setColor(Theme.ENCRE_DOUCE);
			g2.drawString(legende, x, getHeight() - getMarge() - 14);
			g2.dispose();
		}
	}
}
