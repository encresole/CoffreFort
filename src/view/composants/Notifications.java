package view.composants;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.Timer;

/**
 * Petites notifications (« toasts ») qui glissent depuis le coin en haut à droite,
 * restent quelques secondes puis disparaissent en fondu. Un clic les ferme tout de suite.
 */
public class Notifications {

	/**
	 * Le type d'une notification (donne sa couleur et son icône).
	 */
	public enum Type {
		/** Information neutre. */
		INFO,
		/** Action réussie. */
		SUCCES,
		/** Erreur ou refus du serveur. */
		ERREUR
	}

	private final JRootPane racine;
	private final List<Toast> toasts = new ArrayList<Toast>();

	/**
	 * @param racine la racine de la fenêtre où afficher les notifications
	 */
	public Notifications(JRootPane racine) {
		this.racine = racine;
	}

	/**
	 * Affiche une notification.
	 * @param type le type de notification
	 * @param titre le titre en gras
	 * @param message le texte en dessous (peut être null)
	 */
	public void afficher(Type type, String titre, String message) {
		Toast toast = new Toast(type, titre, message);
		JLayeredPane calques = racine.getLayeredPane();
		calques.add(toast, JLayeredPane.POPUP_LAYER);
		toasts.add(0, toast);
		place();
		Animation.lancer(420, 0, true, t -> {
			toast.apparition = t;
			toast.repaint();
		}, null);
		Timer attente = new Timer(type == Type.ERREUR ? 5200 : 3600, e -> retirer(toast));
		attente.setRepeats(false);
		attente.start();
	}

	/**
	 * Fait disparaître une notification puis remonte les autres.
	 * @param toast la notification
	 */
	private void retirer(Toast toast) {
		if (toast.retire) return;
		toast.retire = true;
		Animation.lancer(260, t -> {
			toast.apparition = 1 - t;
			toast.repaint();
		}, () -> {
			JLayeredPane calques = racine.getLayeredPane();
			calques.remove(toast);
			toasts.remove(toast);
			calques.repaint();
			place();
		});
	}

	/**
	 * Empile les notifications en haut à droite, la plus récente en haut.
	 */
	private void place() {
		JLayeredPane calques = racine.getLayeredPane();
		int y = 46;
		for (Toast toast : toasts) {
			Dimension d = toast.getPreferredSize();
			toast.setBounds(calques.getWidth() - d.width - 16, y, d.width, d.height);
			toast.validate();
			y += d.height - 22;
		}
	}

	/**
	 * Une notification : une petite carte de verre avec une icône, un titre et un message.
	 */
	private class Toast extends Verre {
		private static final long serialVersionUID = 1L;
		double apparition = 0;
		boolean retire = false;

		/**
		 * @param type le type de notification
		 * @param titre le titre
		 * @param message le message, ou null
		 */
		Toast(Type type, String titre, String message) {
			super(Style.FLOTTANT, 18, 12, new BorderLayout(12, 2));
			Color couleur = type == Type.ERREUR ? Theme.DANGER : (type == Type.SUCCES ? Theme.SUCCES : Theme.accent());
			String icone = type == Type.ERREUR ? Icone.ALERTE : (type == Type.SUCCES ? Icone.COCHE : Icone.ETINCELLE);
			JLabel pastille = new JLabel(new Icone(icone, 18, Color.WHITE)) {
				private static final long serialVersionUID = 1L;

				@Override
				protected void paintComponent(Graphics g) {
					Graphics2D g2 = (Graphics2D) g.create();
					Theme.lisse(g2);
					g2.setColor(couleur);
					g2.fillOval(0, (getHeight() - 32) / 2, 32, 32);
					g2.dispose();
					super.paintComponent(g);
				}
			};
			pastille.setPreferredSize(new Dimension(32, 32));
			add(pastille, BorderLayout.WEST);

			JComponent textes = new javax.swing.JPanel(new BorderLayout(0, 2));
			textes.setOpaque(false);
			JLabel t = TitreMixte.label(titre, Theme.moyen(13.5f), Theme.ENCRE);
			textes.add(t, BorderLayout.NORTH);
			if (message != null && !message.isEmpty()) {
				JLabel m = TitreMixte.label("<html><div style='width:230px'>" + message + "</div></html>", Theme.texte(12.5f),
						Theme.ENCRE_DOUCE);
				textes.add(m, BorderLayout.CENTER);
			}
			textes.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
			add(textes, BorderLayout.CENTER);
			addMouseListener(new MouseAdapter() {
				@Override
				public void mouseClicked(MouseEvent e) {
					retirer(Toast.this);
				}
			});
		}

		@Override
		public Dimension getPreferredSize() {
			Dimension d = super.getPreferredSize();
			return new Dimension(Math.max(330, Math.min(380, d.width)), d.height);
		}

		@Override
		public void paint(Graphics g) {
			Graphics2D g2 = (Graphics2D) g.create();
			double a = Math.max(0, Math.min(1, apparition));
			g2.translate((1 - apparition) * 40, 0);
			g2.setComposite(AlphaComposite.SrcOver.derive((float) a));
			super.paint(g2);
			g2.dispose();
		}
	}
}
