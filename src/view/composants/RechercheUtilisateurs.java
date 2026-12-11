package view.composants;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Recherche d'utilisateurs « au fil de la frappe » : à chaque lettre, on demande au serveur
 * les comptes qui correspondent, et les propositions apparaissent sous le champ en glissant.
 * On choisit à la souris ou avec les flèches et Entrée.
 * <p>
 * Pour ne pas inonder le serveur, la demande part 120 ms après la dernière touche.
 */
public class RechercheUtilisateurs extends JPanel {
	private static final long serialVersionUID = 1L;

	private final ChampTexte champ = new ChampTexte("Rechercher un utilisateur…", Icone.LOUPE);
	private final JPanel liste = new JPanel();
	private final List<LigneSuggestion> lignes = new ArrayList<LigneSuggestion>();
	private final Timer attente;
	private Consumer<String> demande;
	private Consumer<String> choix;
	private int surligne = -1;
	private double hauteurListe = 0;
	private Timer animation;
	private String choisi;

	/**
	 * Crée le champ et la liste (vide) des propositions.
	 */
	public RechercheUtilisateurs() {
		super(new BorderLayout(0, 6));
		setOpaque(false);
		add(champ, BorderLayout.NORTH);
		liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
		liste.setOpaque(false);
		JPanel cadre = new JPanel(new BorderLayout()) {
			private static final long serialVersionUID = 1L;

			@Override
			public Dimension getPreferredSize() {
				return new Dimension(super.getPreferredSize().width, (int) hauteurListe);
			}
		};
		cadre.setOpaque(false);
		cadre.add(liste, BorderLayout.NORTH);
		add(cadre, BorderLayout.CENTER);

		attente = new Timer(120, e -> {
			if (demande != null) demande.accept(texte());
		});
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
		champ.addFocusListener(new java.awt.event.FocusAdapter() {
			@Override
			public void focusGained(java.awt.event.FocusEvent e) {
				if (choisi == null) attente.restart();
			}
		});
		champ.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				if (lignes.isEmpty()) return;
				if (e.getKeyCode() == KeyEvent.VK_DOWN) {
					surligne(Math.min(lignes.size() - 1, surligne + 1));
					e.consume();
				} else if (e.getKeyCode() == KeyEvent.VK_UP) {
					surligne(Math.max(0, surligne - 1));
					e.consume();
				} else if (e.getKeyCode() == KeyEvent.VK_ENTER && surligne >= 0) {
					choisir(lignes.get(surligne).nom);
					e.consume();
				}
			}
		});
	}

	/**
	 * Le texte a changé : on oublie le choix précédent et on relance la recherche.
	 */
	private void aChange() {
		if (choisi != null && !choisi.equals(texte())) choisi = null;
		if (choisi == null) attente.restart();
	}

	/**
	 * @param action appelée avec le texte tapé, pour demander des propositions au serveur
	 */
	public void setDemande(Consumer<String> action) {
		demande = action;
	}

	/**
	 * @param action appelée avec le nom de l'utilisateur choisi
	 */
	public void setChoix(Consumer<String> action) {
		choix = action;
	}

	/**
	 * @return le texte tapé, en minuscules et sans espaces autour
	 */
	public String texte() {
		return champ.getText().trim().toLowerCase();
	}

	/**
	 * @return l'utilisateur choisi dans la liste, ou null s'il n'y en a pas
	 */
	public String getChoisi() {
		return choisi;
	}

	/**
	 * Remplit le champ avec un nom (sans ouvrir la liste).
	 * @param nom le nom de l'utilisateur
	 */
	public void preremplir(String nom) {
		choisi = nom;
		champ.setText(nom);
	}

	/**
	 * Donne le focus au champ.
	 */
	public void focus() {
		champ.requestFocusInWindow();
	}

	/**
	 * Affiche les propositions reçues du serveur. Une réponse à une ancienne recherche
	 * (l'utilisateur a continué de taper) est ignorée.
	 * @param recherche le texte de la recherche à laquelle le serveur répond
	 * @param noms les utilisateurs proposés
	 */
	public void setSuggestions(String recherche, List<String> noms) {
		if (!recherche.equals(texte()) || choisi != null) return;
		liste.removeAll();
		lignes.clear();
		int i = 0;
		for (String nom : noms) {
			LigneSuggestion ligne = new LigneSuggestion(nom, recherche);
			lignes.add(ligne);
			liste.add(ligne);
			ligne.apparaitre(i++ * 35);
		}
		surligne = lignes.isEmpty() ? -1 : 0;
		if (!lignes.isEmpty()) lignes.get(0).survol.fixe(1);
		if (noms.isEmpty() && !recherche.isEmpty()) {
			LigneSuggestion vide = new LigneSuggestion(null, recherche);
			liste.add(vide);
			vide.apparaitre(0);
		}
		animeHauteur(liste.getPreferredSize().height);
	}

	/**
	 * Choisit un utilisateur : le nom va dans le champ et la liste se replie.
	 * @param nom l'utilisateur choisi
	 */
	private void choisir(String nom) {
		choisi = nom;
		champ.setText(nom);
		lignes.clear();
		animeHauteur(0);
		if (choix != null) choix.accept(nom);
	}

	/**
	 * @param i la ligne à mettre en avant (navigation au clavier)
	 */
	private void surligne(int i) {
		surligne = i;
		for (int k = 0; k < lignes.size(); k++) lignes.get(k).survol.vers(k == i ? 1 : 0);
	}

	/**
	 * Fait glisser la hauteur de la liste jusqu'à une nouvelle valeur.
	 * @param cible la hauteur à atteindre
	 */
	private void animeHauteur(int cible) {
		final double depart = hauteurListe;
		if (animation != null) animation.stop();
		animation = Animation.lancer(300, t -> {
			hauteurListe = depart + (cible - depart) * t;
			revalidate();
			repaint();
			// La carte qui contient la recherche s'agrandit aussi
			if (getParent() != null) getParent().revalidate();
			java.awt.Container haut = getTopLevelAncestor();
			JComponent superposition = (JComponent) javax.swing.SwingUtilities.getAncestorOfClass(Superposition.class, this);
			if (superposition != null) superposition.revalidate();
			if (haut != null) haut.repaint();
		}, null);
	}

	/**
	 * Une proposition : avatar, nom (la partie tapée en gras) et une flèche.
	 */
	private class LigneSuggestion extends JComponent {
		private static final long serialVersionUID = 1L;
		final String nom;
		final String recherche;
		final ValeurAnimee survol = new ValeurAnimee(this, 0, 150);
		double apparition = 0;

		/**
		 * @param nom l'utilisateur proposé, ou null pour la ligne « aucun résultat »
		 * @param recherche le texte tapé
		 */
		LigneSuggestion(String nom, String recherche) {
			this.nom = nom;
			this.recherche = recherche;
			setOpaque(false);
			if (nom != null) {
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter() {
					@Override
					public void mouseEntered(MouseEvent e) {
						surligne(lignes.indexOf(LigneSuggestion.this));
					}

					@Override
					public void mousePressed(MouseEvent e) {
						choisir(LigneSuggestion.this.nom);
					}
				});
			}
		}

		/**
		 * @param attente le délai avant l'apparition, en millisecondes (effet « cascade »)
		 */
		void apparaitre(int attente) {
			Animation.lancer(260, attente, false, t -> {
				apparition = t;
				repaint();
			}, null);
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(100, 46);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(Integer.MAX_VALUE, 46);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) apparition));
			g2.translate(0, (1 - apparition) * 8);
			double s = survol.get();
			if (s > 0.01) {
				g2.setColor(new Color(255, 255, 255, (int) (200 * s)));
				g2.fill(new RoundRectangle2D.Double(0, 2, getWidth(), getHeight() - 4, 14, 14));
			}
			if (nom == null) {
				g2.setFont(Theme.texte(13f));
				g2.setColor(Theme.ENCRE_DOUCE);
				g2.drawString("Aucun utilisateur ne commence par « " + recherche + " »", 14, 28);
				g2.dispose();
				return;
			}
			Avatar.peindre(g2, nom, null, 10, 9, 28, false);
			int x = 50;
			int y = 28;
			int debut = nom.indexOf(recherche);
			if (recherche.isEmpty() || debut < 0) {
				g2.setFont(Theme.texte(14f));
				g2.setColor(Theme.ENCRE);
				g2.drawString(nom, x, y);
			} else {
				String[] parties = { nom.substring(0, debut), nom.substring(debut, debut + recherche.length()),
						nom.substring(debut + recherche.length()) };
				for (int i = 0; i < 3; i++) {
					g2.setFont(i == 1 ? Theme.moyen(14f) : Theme.texte(14f));
					g2.setColor(i == 1 ? Theme.ENCRE : Theme.ENCRE_DOUCE);
					g2.drawString(parties[i], x, y);
					x += g2.getFontMetrics().stringWidth(parties[i]);
				}
			}
			if (s > 0.01) {
				g2.setFont(Theme.texte(11.5f));
				FontMetrics fm = g2.getFontMetrics();
				String aide = "Entrée";
				g2.setColor(Theme.alpha(Theme.ENCRE_PALE, (int) (95 * s)));
				g2.drawString(aide, getWidth() - fm.stringWidth(aide) - 14, y);
			}
			g2.dispose();
		}
	}
}
