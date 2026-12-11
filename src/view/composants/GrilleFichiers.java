package view.composants;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.event.InputEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import model.Configs;

/**
 * Grille de fichiers sous forme de cartes. Le nombre de colonnes s'adapte à la largeur.
 * <ul>
 * <li>clic : sélectionne un fichier ; Ctrl + clic : ajoute ou retire de la sélection ;</li>
 * <li>double-clic : ouvre le fichier (aperçu ou téléchargement) ;</li>
 * <li>les cartes apparaissent l'une après l'autre (effet « cascade ») et se soulèvent au survol.</li>
 * </ul>
 * En mode photos, les cartes sont carrées et affichent la miniature de l'image.
 */
public class GrilleFichiers extends JPanel implements Scrollable {
	private static final long serialVersionUID = 1L;
	private static final int ECART = 14;

	private final boolean modePhotos;
	private final List<CarteFichier> cartes = new ArrayList<CarteFichier>();
	private final Set<String> selection = new LinkedHashSet<String>();
	private final Map<String, Image> apercus = new HashMap<String, Image>();
	private Consumer<List<String>> actionSelection;
	private Consumer<String> actionOuvrir;
	private int derniereLargeur = -1;

	/**
	 * @param modePhotos true pour des cartes carrées avec miniature (photos masquées)
	 */
	public GrilleFichiers(boolean modePhotos) {
		super(null);
		this.modePhotos = modePhotos;
		setOpaque(false);
		// Un clic dans le vide enlève la sélection
		addMouseListener(new MouseAdapter() {
			@Override
			public void mousePressed(MouseEvent e) {
				selection.clear();
				majSelection();
			}
		});
	}

	/**
	 * @param action appelée avec les noms des fichiers sélectionnés à chaque changement
	 */
	public void setActionSelection(Consumer<List<String>> action) {
		actionSelection = action;
	}

	/**
	 * @param action appelée avec le nom du fichier double-cliqué
	 */
	public void setActionOuvrir(Consumer<String> action) {
		actionOuvrir = action;
	}

	/**
	 * Remplace les fichiers affichés. Les cartes déjà présentes restent en place,
	 * seules les nouvelles apparaissent avec une animation.
	 * @param noms les noms des fichiers (noms complets, tels que sur le serveur)
	 */
	public void setFichiers(List<String> noms) {
		Map<String, CarteFichier> anciennes = new HashMap<String, CarteFichier>();
		for (CarteFichier carte : cartes) anciennes.put(carte.nom, carte);
		removeAll();
		cartes.clear();
		int nouvelles = 0;
		for (String nom : noms) {
			CarteFichier carte = anciennes.get(nom);
			if (carte == null) {
				carte = new CarteFichier(nom);
				carte.apparaitre(Math.min(nouvelles++, 12) * 40);
			}
			cartes.add(carte);
			add(carte);
		}
		selection.retainAll(noms);
		majSelection();
		revalidate();
		repaint();
	}

	/**
	 * @param nom le nom d'une photo
	 * @param image sa miniature (affichée dans la carte)
	 */
	public void setApercu(String nom, Image image) {
		apercus.put(nom, image);
		repaint();
	}

	/**
	 * Oublie toutes les miniatures (quand on verrouille les photos).
	 */
	public void videApercus() {
		apercus.clear();
		repaint();
	}

	/**
	 * @return les noms des fichiers sélectionnés
	 */
	public List<String> getSelection() {
		return new ArrayList<String>(selection);
	}

	/**
	 * Vide la sélection.
	 */
	public void deselectionne() {
		selection.clear();
		majSelection();
	}

	/**
	 * @return true si la grille n'affiche aucun fichier
	 */
	public boolean estVide() {
		return cartes.isEmpty();
	}

	/**
	 * Met à jour l'affichage des cartes sélectionnées et prévient l'écouteur.
	 */
	private void majSelection() {
		for (CarteFichier carte : cartes) carte.choisie.vers(selection.contains(carte.nom) ? 1 : 0);
		if (actionSelection != null) actionSelection.accept(getSelection());
	}

	/**
	 * @return la largeur minimale d'une carte
	 */
	private int largeurMin() {
		return modePhotos ? 190 : 176;
	}

	/**
	 * @param largeur la largeur disponible
	 * @return le nombre de colonnes
	 */
	private int colonnes(int largeur) {
		return Math.max(1, (largeur + ECART) / (largeurMin() + ECART));
	}

	/**
	 * @param largeurCarte la largeur d'une carte
	 * @return la hauteur d'une carte
	 */
	private int hauteurCarte(int largeurCarte) {
		return modePhotos ? (int) (largeurCarte * 0.82) : 150;
	}

	@Override
	public void doLayout() {
		int w = getWidth();
		if (w != derniereLargeur) {
			// La largeur a changé : le nombre de lignes (donc la hauteur voulue) aussi
			derniereLargeur = w;
			javax.swing.SwingUtilities.invokeLater(this::revalidate);
		}
		int n = colonnes(w);
		int lc = (w - ECART * (n - 1)) / n;
		int hc = hauteurCarte(lc);
		for (int i = 0; i < cartes.size(); i++) {
			int col = i % n;
			int ligne = i / n;
			cartes.get(i).setBounds(col * (lc + ECART), ligne * (hc + ECART) + 6, lc, hc);
		}
	}

	@Override
	public Dimension getPreferredSize() {
		int w = getWidth();
		if (w <= 0 && getParent() != null) {
			java.awt.Insets bords = getParent().getInsets();
			w = getParent().getWidth() - bords.left - bords.right;
		}
		if (w <= 0) w = 600;
		int n = colonnes(w);
		int lc = (w - ECART * (n - 1)) / n;
		int lignes = (cartes.size() + n - 1) / n;
		return new Dimension(w, lignes * (hauteurCarte(lc) + ECART) + 12);
	}

	@Override
	public Dimension getPreferredScrollableViewportSize() {
		return getPreferredSize();
	}

	@Override
	public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
		return 40;
	}

	@Override
	public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
		return orientation == SwingConstants.VERTICAL ? visibleRect.height : visibleRect.width;
	}

	@Override
	public boolean getScrollableTracksViewportWidth() {
		return true;
	}

	@Override
	public boolean getScrollableTracksViewportHeight() {
		return false;
	}

	/**
	 * Une carte de fichier : tuile colorée avec l'icône du type, nom et sous-titre.
	 */
	private class CarteFichier extends JComponent {
		private static final long serialVersionUID = 1L;
		final String nom;
		final String affichage;
		final String auteur;
		final ValeurAnimee survol = new ValeurAnimee(this, 0, 200);
		final ValeurAnimee choisie = new ValeurAnimee(this, 0, 220);
		double apparition = 1;

		/**
		 * @param nom le nom complet du fichier
		 */
		CarteFichier(String nom) {
			this.nom = nom;
			String visible = Configs.nomVisible(nom);
			int de = visible.lastIndexOf(" (de ");
			if (de > 0 && visible.endsWith(")")) {
				affichage = visible.substring(0, de);
				auteur = visible.substring(de + 5, visible.length() - 1);
			} else {
				affichage = visible;
				auteur = null;
			}
			setOpaque(false);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setToolTipText(visible);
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
					boolean ctrl = (e.getModifiersEx() & (InputEvent.CTRL_DOWN_MASK | InputEvent.META_DOWN_MASK)) != 0;
					if (ctrl) {
						if (!selection.remove(CarteFichier.this.nom)) selection.add(CarteFichier.this.nom);
					} else if (e.getClickCount() == 1) {
						selection.clear();
						selection.add(CarteFichier.this.nom);
					}
					majSelection();
					if (e.getClickCount() == 2 && actionOuvrir != null) actionOuvrir.accept(CarteFichier.this.nom);
				}
			});
		}

		/**
		 * @param attente le délai avant l'apparition, en millisecondes
		 */
		void apparaitre(int attente) {
			apparition = 0;
			Animation.lancer(480, attente, false, t -> {
				apparition = t;
				repaint();
			}, null);
		}

		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			Theme.lisse(g2);
			double s = survol.get();
			double c = choisie.get();
			g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, apparition))));
			// La carte monte un peu en apparaissant et se soulève au survol
			g2.translate(0, (1 - apparition) * 18 - 3 * s);
			int w = getWidth();
			int h = getHeight() - 6;
			RoundRectangle2D forme = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, 22, 22);

			Effets.ombre(g2, new Rectangle(0, 0, w, h), 11, 10, (int) (3 + 4 * s), (int) (30 + 30 * s));
			g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, (int) (175 + 50 * s)), 0, h,
					new Color(255, 250, 247, (int) (125 + 50 * s))));
			g2.fill(forme);

			Image apercu = apercus.get(nom);
			if (modePhotos) {
				peindrePhoto(g2, forme, w, h, apercu);
			} else {
				peindreFichier(g2, w, h);
			}

			// Liseré : blanc, ou couleur d'accent quand la carte est sélectionnée
			g2.setStroke(new BasicStroke((float) (1 + 1.2 * c)));
			g2.setColor(Theme.melange(new Color(255, 255, 255, 200), Theme.accent(), c));
			g2.draw(forme);
			if (c > 0.01) {
				double r = 11 * c;
				double cx = w - 20;
				double cy = 20;
				g2.setColor(Theme.accent());
				g2.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
				Graphics2D gc = (Graphics2D) g2.create();
				gc.translate(cx - 7, cy - 7);
				gc.scale(14 / 24.0, 14 / 24.0);
				gc.setColor(Color.WHITE);
				gc.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				Icone.dessine(gc, Icone.COCHE);
				gc.dispose();
			}
			g2.dispose();
		}

		/**
		 * Contenu d'une carte de fichier ordinaire.
		 * @param g2 le contexte graphique
		 * @param w la largeur
		 * @param h la hauteur
		 */
		private void peindreFichier(Graphics2D g2, int w, int h) {
			Color couleur = Icone.couleurFichier(affichage);
			RoundRectangle2D tuile = new RoundRectangle2D.Double(16, 16, 46, 46, 16, 16);
			g2.setPaint(new GradientPaint(16, 16, Theme.melange(couleur, Color.WHITE, 0.25), 16, 62, couleur));
			g2.fill(tuile);
			g2.setPaint(new GradientPaint(16, 16, new Color(255, 255, 255, 90), 16, 40, new Color(255, 255, 255, 0)));
			g2.fill(tuile);
			new Icone(Icone.pourFichier(affichage), 24, Color.WHITE).paintIcon(this, g2, 27, 27);

			String ext = Icone.extension(affichage).toUpperCase();
			if (!ext.isEmpty()) {
				g2.setFont(Theme.etiquette(9.5f));
				FontMetrics fe = g2.getFontMetrics();
				int le = fe.stringWidth(ext) + 14;
				g2.setColor(new Color(0x2A, 0x1B, 0x16, 18));
				g2.fill(new RoundRectangle2D.Double(w - le - 14, 18, le, 20, 20, 20));
				g2.setColor(Theme.ENCRE_DOUCE);
				g2.drawString(ext, w - le - 7, 32);
			}

			g2.setFont(Theme.moyen(13.5f));
			g2.setColor(Theme.ENCRE);
			g2.drawString(coupe(g2, affichage, w - 32), 16, h - 38);
			g2.setFont(Theme.texte(12f));
			if (auteur != null) {
				Avatar.peindre(g2, auteur, null, 16, h - 29, 16, false);
				g2.setColor(Theme.ENCRE_DOUCE);
				g2.drawString(coupe(g2, "Partagé par " + auteur, w - 56), 38, h - 16);
			} else {
				g2.setColor(Theme.ENCRE_PALE);
				g2.drawString("Chiffré · AES-256", 16, h - 16);
			}
		}

		/**
		 * Contenu d'une carte photo : la miniature, ou un reflet animé en attendant.
		 * @param g2 le contexte graphique
		 * @param forme la forme de la carte
		 * @param w la largeur
		 * @param h la hauteur
		 * @param apercu la miniature, ou null si elle n'est pas encore arrivée
		 */
		private void peindrePhoto(Graphics2D g2, RoundRectangle2D forme, int w, int h, Image apercu) {
			Graphics2D gi = (Graphics2D) g2.create();
			RoundRectangle2D cadre = new RoundRectangle2D.Double(6, 6, w - 12, h - 12, 17, 17);
			gi.clip(cadre);
			if (apercu != null) {
				int iw = apercu.getWidth(null);
				int ih = apercu.getHeight(null);
				double echelle = Math.max((w - 12) / (double) iw, (h - 12) / (double) ih) * (1 + 0.04 * survol.get());
				int dw = (int) (iw * echelle);
				int dh = (int) (ih * echelle);
				gi.drawImage(apercu, (w - dw) / 2, (h - dh) / 2, dw, dh, null);
			} else {
				// Reflet qui passe en boucle pendant le chargement
				gi.setColor(new Color(0x2A, 0x1B, 0x16, 20));
				gi.fill(cadre);
				double phase = (System.currentTimeMillis() % 1400) / 1400.0;
				int x = (int) (-w + phase * 2 * w);
				gi.setPaint(new GradientPaint(x, 0, new Color(255, 255, 255, 0), x + w / 2f, 0, new Color(255, 255, 255, 140), true));
				gi.fill(cadre);
				new Icone(Icone.IMAGE, 30, Theme.ENCRE_PALE).paintIcon(this, gi, (w - 30) / 2, (h - 30) / 2 - 8);
				repaint(60);
			}
			// Bandeau en verre en bas, avec le nom
			RoundRectangle2D bandeau = new RoundRectangle2D.Double(12, h - 46, w - 24, 34, 12, 12);
			gi.setColor(new Color(30, 18, 14, 120));
			gi.fill(bandeau);
			gi.setFont(Theme.moyen(12f));
			gi.setColor(Color.WHITE);
			gi.drawString(coupe(gi, affichage, w - 48), 24, h - 24);
			gi.dispose();
		}
	}

	/**
	 * Coupe un texte trop long et ajoute « … ».
	 * @param g le contexte graphique (pour mesurer)
	 * @param texte le texte
	 * @param largeurMax la largeur disponible
	 * @return le texte, raccourci si besoin
	 */
	public static String coupe(Graphics2D g, String texte, int largeurMax) {
		FontMetrics fm = g.getFontMetrics();
		if (fm.stringWidth(texte) <= largeurMax) return texte;
		String resultat = texte;
		while (resultat.length() > 1 && fm.stringWidth(resultat + "…") > largeurMax) {
			resultat = resultat.substring(0, resultat.length() - 1);
		}
		return resultat + "…";
	}
}
