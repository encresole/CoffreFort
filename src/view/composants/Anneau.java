package view.composants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;

/**
 * Graphique circulaire de l'espace utilisé : un anneau qui se remplit en douceur jusqu'au
 * pourcentage voulu, avec le pourcentage au centre. Autour, de petites bulles (les initiales
 * des personnes qui vous ont partagé des fichiers) tournent lentement en orbite.
 */
public class Anneau extends JComponent {
	private static final long serialVersionUID = 1L;

	private final ValeurAnimee valeur = new ValeurAnimee(this, 0, 1100);
	private final int diametre;
	private final boolean surAccent;
	private String legende;
	private List<String> orbite = new ArrayList<String>();

	/**
	 * @param diametre le diamètre de l'anneau
	 * @param surAccent true si l'anneau est posé sur une carte de couleur (il est alors blanc)
	 * @param legende le petit texte sous le pourcentage
	 */
	public Anneau(int diametre, boolean surAccent, String legende) {
		this.diametre = diametre;
		this.surAccent = surAccent;
		this.legende = legende;
		setOpaque(false);
	}

	/**
	 * @param fraction la part remplie, de 0 à 1 (l'anneau glisse jusqu'à cette valeur)
	 */
	public void setValeur(double fraction) {
		valeur.vers(Math.max(0, Math.min(1, fraction)));
	}

	/**
	 * @param texte le petit texte sous le pourcentage
	 */
	public void setLegende(String texte) {
		legende = texte;
		repaint();
	}

	/**
	 * @param noms les noms à afficher en bulles autour de l'anneau (6 au maximum)
	 */
	public void setOrbite(List<String> noms) {
		orbite = new ArrayList<String>(noms.subList(0, Math.min(6, noms.size())));
		revalidate(); // la marge réservée aux bulles change la taille de l'anneau
		repaint();
	}

	@Override
	public Dimension getPreferredSize() {
		int marge = orbite.isEmpty() ? 0 : 60;
		return new Dimension(diametre + marge, diametre + marge);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g.create();
		Theme.lisse(g2);
		double cx = getWidth() / 2.0;
		double cy = getHeight() / 2.0;
		double r = diametre / 2.0 - 8;
		float epaisseur = Math.max(6f, diametre / 16f);

		Color piste = surAccent ? new Color(255, 255, 255, 60) : Theme.alpha(Theme.ENCRE, 22);
		Color plein = surAccent ? Color.WHITE : Theme.accent();
		g2.setStroke(new BasicStroke(epaisseur, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g2.setColor(piste);
		g2.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));

		double v = valeur.get();
		if (v > 0.002) {
			Arc2D arc = new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 90, -360 * v, Arc2D.OPEN);
			// Halo lumineux sous l'arc
			g2.setStroke(new BasicStroke(epaisseur + 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.setColor(Theme.alpha(plein, 45));
			g2.draw(arc);
			g2.setStroke(new BasicStroke(epaisseur, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.setColor(v > 0.9 && !surAccent ? Theme.DANGER : plein);
			g2.draw(arc);
		}

		// Pourcentage au centre
		String pourcentage = Math.round(v * 100) + " %";
		g2.setFont(Theme.titre(diametre / 4.6f));
		FontMetrics fm = g2.getFontMetrics();
		g2.setColor(surAccent ? Color.WHITE : Theme.ENCRE);
		int yTexte = (int) cy + fm.getAscent() / 2 - (legende == null ? 0 : 6);
		g2.drawString(pourcentage, (int) (cx - fm.stringWidth(pourcentage) / 2.0), yTexte);
		if (legende != null) {
			g2.setFont(Theme.etiquette(diametre / 14f));
			FontMetrics fl = g2.getFontMetrics();
			g2.setColor(surAccent ? new Color(255, 255, 255, 190) : Theme.ENCRE_DOUCE);
			g2.drawString(legende, (int) (cx - fl.stringWidth(legende) / 2.0), yTexte + fl.getHeight() + 2);
		}

		// Bulles en orbite
		double phase = Fond.get() != null ? Fond.get().getPhase() : 0;
		double rayonOrbite = diametre / 2.0 + 14;
		for (int i = 0; i < orbite.size(); i++) {
			double angle = phase * 0.25 + i * 2 * Math.PI / orbite.size();
			double bx = cx + Math.cos(angle) * rayonOrbite;
			double by = cy + Math.sin(angle) * rayonOrbite;
			Avatar.peindre(g2, orbite.get(i), null, (int) bx - 15, (int) by - 15, 30, true);
		}
		g2.dispose();
	}
}
