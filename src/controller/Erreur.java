package controller;

import java.awt.BorderLayout;
import java.awt.GridBagLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Petite fenêtre qui affiche un message d'erreur à l'utilisateur, avec un bouton pour la fermer.
 */
public class Erreur extends Error {
	private static final long serialVersionUID = 1L;
	
	/**
	 * Ouvre la fenêtre d'erreur.
	 * @param erreur le message à afficher
	 */
	public Erreur(String erreur) {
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
