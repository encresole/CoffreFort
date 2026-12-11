package controller;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Affiche un message d'erreur à l'utilisateur.
 * <p>
 * Si une interface a été enregistrée avec {@link #setAfficheur(Consumer)} (la fenêtre du client),
 * le message lui est transmis et elle l'affiche à sa façon (une notification animée).
 * Sinon, une petite fenêtre s'ouvre avec le message et un bouton pour la fermer.
 */
public class Erreur {

	private static Consumer<String> afficheur;

	/**
	 * @param action ce qui affiche les messages d'erreur (null pour revenir à la petite fenêtre)
	 */
	public static void setAfficheur(Consumer<String> action) {
		afficheur = action;
	}

	/**
	 * Affiche le message d'erreur.
	 * @param erreur le message à afficher
	 */
	public Erreur(String erreur) {
		if (afficheur != null) {
			afficheur.accept(erreur);
			return;
		}
		JFrame frame = new JFrame("Erreur");
		frame.setSize(300,200);
		frame.setLayout(new BorderLayout());

		JPanel center = new JPanel();
		center.setLayout(new GridBagLayout());

		JLabel indication = new JLabel("<html><body style='width: 180px; text-align: center'>" + erreur + "</body></html>");
		center.add(indication);
		frame.add(center);

		JButton ok = new JButton("fermer");
		ok.addActionListener(e -> frame.dispose());
		frame.add(ok, BorderLayout.SOUTH);
		frame.setVisible(true);
	}

}
