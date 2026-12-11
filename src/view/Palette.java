package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import model.Configs;
import view.composants.Animation;
import view.composants.Avatar;
import view.composants.ChampTexte;
import view.composants.Icone;
import view.composants.Superposition;
import view.composants.Theme;
import view.composants.ValeurAnimee;
import view.composants.Verre;

/**
 * Palette de recherche (Ctrl+K), comme « ⌘K, c'est trouvé » dans la vidéo de référence :
 * on tape quelques lettres et on retrouve aussitôt une page, un fichier, une action ou un
 * utilisateur (proposé par le serveur) à qui partager quelque chose.
 * <p>
 * Flèches haut/bas pour choisir, Entrée pour valider, Échap pour fermer.
 */
class Palette {
	private final Espace espace;
	private final Superposition superposition;
	private final Verre carte;
	private final ChampTexte champ = new ChampTexte("Rechercher une page, un fichier, un utilisateur…", Icone.LOUPE);
	private final JPanel liste = new JPanel();
	private final List<Ligne> lignes = new ArrayList<Ligne>();
	private final Timer attente;
	private List<String> utilisateurs = new ArrayList<String>();
	private int choisie = 0;

	/**
	 * Un résultat de la recherche.
	 */
	private static class Resultat {
		final String section;
		final String icone;
		final Color couleur;
		final String titre;
		final String aide;
		final Runnable action;
		final String avatar;

		/**
		 * @param section la catégorie (PAGES, FICHIERS...)
		 * @param icone l'icône (ou null si on affiche un avatar)
		 * @param couleur la couleur de la tuile de l'icône
		 * @param titre le texte principal
		 * @param aide le petit texte à droite
		 * @param action ce qui se passe quand on le choisit
		 * @param avatar le nom de l'utilisateur pour afficher son avatar (ou null)
		 */
		Resultat(String section, String icone, Color couleur, String titre, String aide, Runnable action, String avatar) {
			this.section = section;
			this.icone = icone;
			this.couleur = couleur;
			this.titre = titre;
			this.aide = aide;
			this.action = action;
			this.avatar = avatar;
		}
	}

	/**
	 * @param espace l'espace personnel
	 */
	private Palette(Espace espace) {
		this.espace = espace;
		carte = new Verre(Verre.Style.FLOTTANT, 24, 12, new BorderLayout(0, 8)) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(640, super.getPreferredSize().height);
			}
		};
		champ.setFont(Theme.texte(16f));
		champ.setPreferredSize(new Dimension(600, 50));
		carte.add(champ, BorderLayout.NORTH);
		liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
		liste.setOpaque(false);
		liste.setBorder(BorderFactory.createEmptyBorder(0, 2, 4, 2));
		carte.add(liste, BorderLayout.CENTER);

		attente = new Timer(120, e -> espace.client().chercheUtilisateurs(texte()));
		attente.setRepeats(false);
		champ.getDocument().addDocumentListener(new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) {
				aChange();
			}

			@Override
			public void removeUpdate(DocumentEvent e) {
				aChange();
			}

			@Override
			public void changedUpdate(DocumentEvent e) {
				aChange();
			}
		});
		champ.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (e.getKeyCode() == KeyEvent.VK_DOWN) {
					surligne(Math.min(lignes.size() - 1, choisie + 1));
				} else if (e.getKeyCode() == KeyEvent.VK_UP) {
					surligne(Math.max(0, choisie - 1));
				} else if (e.getKeyCode() == KeyEvent.VK_ENTER && !lignes.isEmpty()) {
					executer(lignes.get(choisie).resultat);
				}
			}
		});
		superposition = Superposition.ouvrir(espace, carte);
		superposition.ancrerEnHaut(0.13);
		superposition.setAction(espace::paletteFermee);
		remplir();
		attente.restart();
		champ.requestFocusInWindow();
	}

	/**
	 * @param espace l'espace personnel
	 * @return la palette ouverte
	 */
	static Palette ouvrir(Espace espace) {
		return new Palette(espace);
	}

	/**
	 * Ferme la palette.
	 */
	void fermer() {
		superposition.fermer();
	}

	/**
	 * @return le texte tapé, en minuscules
	 */
	private String texte() {
		return champ.getText().trim().toLowerCase();
	}

	/**
	 * Le texte a changé : on filtre tout de suite, et on redemande les utilisateurs un peu plus tard.
	 */
	private void aChange() {
		remplir();
		attente.restart();
	}

	/**
	 * Reçoit les utilisateurs proposés par le serveur.
	 * @param recherche le texte recherché
	 * @param noms les utilisateurs
	 */
	void setUtilisateurs(String recherche, List<String> noms) {
		if (!recherche.equals(texte())) return;
		utilisateurs = noms;
		remplir();
	}

	/**
	 * Calcule la liste des résultats pour le texte tapé, et l'affiche.
	 */
	private void remplir() {
		String t = texte();
		List<Resultat> resultats = new ArrayList<Resultat>();
		String[][] pagesConnues = { { "accueil", "Accueil", Icone.MAISON }, { "fichiers", "Mes fichiers", Icone.DOSSIER },
				{ "partages", "Partagés avec moi", Icone.PARTAGE }, { "photos", "Photos masquées", Icone.CADENAS },
				{ "profil", "Profil et apparence", Icone.PROFIL } };
		for (String[] page : pagesConnues) {
			if (t.isEmpty() || page[1].toLowerCase().contains(t)) {
				resultats.add(new Resultat("PAGES", page[2], Theme.accent(), page[1], "Aller à la page", () -> espace.aller(page[0]), null));
			}
		}
		int fichiers = 0;
		for (String nom : espace.getFichiersVisibles()) {
			if (!t.isEmpty() && nom.toLowerCase().contains(t) && fichiers < 5) {
				fichiers++;
				resultats.add(new Resultat("FICHIERS", Icone.pourFichier(nom), Icone.couleurFichier(nom), nom,
						Configs.estImage(nom) ? "Aperçu" : "Télécharger", () -> espace.ouvrirFichier(nom), null));
			}
		}
		for (String user : utilisateurs) {
			resultats.add(new Resultat("UTILISATEURS", null, null, user, "Partager un fichier avec " + user,
					() -> espace.partager(null, user), user));
		}
		String[][] actions = { { "Importer un fichier", Icone.IMPORTER, "fichier" }, { "Ajouter des photos masquées", Icone.OEIL_BARRE, "photos" },
				{ "Partager un fichier", Icone.PARTAGE, "partager" }, { "Se déconnecter", Icone.SORTIE, "sortir" } };
		for (String[] action : actions) {
			if (t.isEmpty() || action[0].toLowerCase().contains(t)) {
				resultats.add(new Resultat("ACTIONS", action[1], Theme.PILULE_SOMBRE, action[0], "Action", () -> {
					if (action[2].equals("fichier")) espace.importer(false);
					else if (action[2].equals("photos")) espace.importer(true);
					else if (action[2].equals("partager")) espace.partager(null, null);
					else espace.client().deconnexion();
				}, null));
			}
		}

		liste.removeAll();
		lignes.clear();
		String section = null;
		int i = 0;
		for (Resultat r : resultats) {
			if (lignes.size() >= 9) break;
			if (!r.section.equals(section)) {
				section = r.section;
				liste.add(new TitreSection(section));
			}
			Ligne ligne = new Ligne(r);
			lignes.add(ligne);
			liste.add(ligne);
			ligne.apparaitre(i++ * 22);
		}
		if (resultats.isEmpty()) liste.add(new TitreSection("AUCUN RÉSULTAT POUR « " + t.toUpperCase() + " »"));
		choisie = 0;
		surligne(0);
		carte.revalidate();
		superposition.revalidate();
		superposition.repaint();
	}

	/**
	 * @param i la ligne à mettre en avant
	 */
	private void surligne(int i) {
		if (lignes.isEmpty()) return;
		choisie = i;
		for (int k = 0; k < lignes.size(); k++) lignes.get(k).survol.vers(k == i ? 1 : 0);
	}

	/**
	 * Ferme la palette puis exécute le résultat choisi.
	 * @param r le résultat
	 */
	private void executer(Resultat r) {
		fermer();
		r.action.run();
	}

	/**
	 * Titre d'une catégorie de résultats.
	 */
	private static class TitreSection extends JComponent {
		private static final long serialVersionUID = 1L;
		private final String texte;

		/**
		 * @param texte le nom de la catégorie
		 */
		TitreSection(String texte) {
			this.texte = texte;
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(100, 28);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 28);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setFont(Theme.etiquette(10f));
			g2.setColor(Theme.ENCRE_PALE);
			g2.drawString(texte, 12, 20);
			g2.dispose();
		}
	}

	/**
	 * Une ligne de résultat : tuile d'icône (ou avatar), titre et aide à droite.
	 */
	private class Ligne extends JComponent {
		private static final long serialVersionUID = 1L;
		final Resultat resultat;
		final ValeurAnimee survol = new ValeurAnimee(this, 0, 140);
		double apparition = 0;

		/**
		 * @param resultat le résultat affiché
		 */
		Ligne(Resultat resultat) {
			this.resultat = resultat;
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseEntered(MouseEvent e) {
					surligne(lignes.indexOf(Ligne.this));
				}

				@Override
				public void mousePressed(MouseEvent e) {
					executer(Ligne.this.resultat);
				}
			});
		}

		/**
		 * @param attente le délai avant l'apparition
		 */
		void apparaitre(int attente) {
			Animation.lancer(240, attente, false, t -> {
				apparition = t;
				repaint();
			}, null);
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(100, 48);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 48);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, apparition))));
			g2.translate((1 - apparition) * 10, 0);
			double s = survol.get();
			if (s > 0.01) {
				g2.setColor(new Color(255, 255, 255, (int) (230 * s)));
				g2.fill(new RoundRectangle2D.Double(0, 2, getWidth(), getHeight() - 4, 14, 14));
				g2.setColor(Theme.alpha(Theme.accent(), (int) (60 * s)));
				g2.draw(new RoundRectangle2D.Double(0.5, 2.5, getWidth() - 1, getHeight() - 5, 14, 14));
			}
			if (resultat.avatar != null) {
				Avatar.peindre(g2, resultat.avatar, null, 10, 9, 30, false);
			} else {
				RoundRectangle2D tuile = new RoundRectangle2D.Double(10, 9, 30, 30, 10, 10);
				g2.setPaint(new GradientPaint(0, 9, Theme.melange(resultat.couleur, Color.WHITE, 0.2), 0, 39, resultat.couleur));
				g2.fill(tuile);
				new Icone(resultat.icone, 16, Color.WHITE).paintIcon(this, g2, 17, 16);
			}
			g2.setFont(Theme.moyen(14f));
			g2.setColor(Theme.ENCRE);
			g2.drawString(view.composants.GrilleFichiers.coupe(g2, resultat.titre, getWidth() - 260), 54, 29);
			g2.setFont(Theme.texte(12f));
			FontMetrics fm = g2.getFontMetrics();
			String aide = s > 0.5 ? resultat.aide + "  ·  Entrée" : resultat.aide;
			g2.setColor(Theme.alpha(Theme.ENCRE, (int) (80 + 70 * s)));
			g2.drawString(aide, getWidth() - fm.stringWidth(aide) - 14, 29);
			g2.dispose();
		}
	}
}
