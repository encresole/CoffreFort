package view;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

/**
 * Page de connexion, avec le bouton « Mot de passe oublié ».
 */
public class PageConnexion extends JPanel{
	private static final long serialVersionUID = 1L;
	
	JLabel indicationUsername = new JLabel("Nom d'utilisateur :");
	JLabel indicationMotDePasse = new JLabel("Mot de passe :");

	JTextField username = new JTextField(18);
	JPasswordField password = new JPasswordField(18);
	
	JPanel actions = new JPanel();
	JButton connexion = new JButton("Se connecter");
	JButton oublie = new JButton("Mot de passe oublié");
	JButton retour = new JButton("Retour");

	private ViewManager viewManager;

	/**
	 * @param viewManager la fenêtre du client
	 */
	public PageConnexion(ViewManager viewManager) {
		this.viewManager = viewManager;
		this.setLayout(new BorderLayout());

		JPanel formulaire = new JPanel(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(5, 5, 5, 5);
		gbc.anchor = GridBagConstraints.WEST;

		gbc.gridx = 0;
		gbc.gridy = 0;
		formulaire.add(indicationUsername, gbc);
		gbc.gridy = 1;
		formulaire.add(indicationMotDePasse, gbc);

		gbc.gridx = 1;
		gbc.gridy = 0;
		formulaire.add(username, gbc);
		gbc.gridy = 1;
		formulaire.add(password, gbc);
		this.add(formulaire, BorderLayout.CENTER);

		connexion.addActionListener(e -> viewManager.client.demandeConnexion(username.getText().toLowerCase().trim(), new String(password.getPassword())));
		retour.addActionListener(e -> viewManager.showFenetrePrincipale());
		oublie.addActionListener(e -> modalOublie());
		actions.add(connexion, BorderLayout.SOUTH);
		actions.add(oublie, BorderLayout.SOUTH);
		actions.add(retour, BorderLayout.SOUTH);
		
		this.add(actions, BorderLayout.SOUTH);
	}
	
	/**
	 * Efface les champs (après une déconnexion).
	 */
	public void vider() {
		username.setText("");
		password.setText("");
	}

	/**
	 * Petite fenêtre qui demande le nom d'utilisateur pour réinitialiser le mot de passe.
	 */
	private void modalOublie() {
		JFrame frame = new JFrame();
		frame.setSize(300,200);
		frame.setLayout(new BorderLayout());
		
		JPanel center = new JPanel();
		center.setLayout(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		
		JLabel indication = new JLabel("Entrez votre nom d'utilisateur :");
		center.add(indication, gbc);
		JTextField user = new JTextField(20);
		user.setSize(100, user.getHeight());
		JButton valider = new JButton("Valider");
		gbc.gridy = 2;
		center.add(user, gbc);
		gbc.gridy = 3;
		center.add(valider, gbc);
		frame.add(center);

		// Le serveur répond avec la question secrète, qui s'affiche dans showReinitialisation
		valider.addActionListener(e -> {
			viewManager.client.demandeQuestion(user.getText().toLowerCase().trim());
			frame.dispose();
		});

		JButton ok = new JButton("fermer");
		ok.addActionListener(e -> frame.dispose());
		frame.add(ok, BorderLayout.SOUTH);
		frame.setVisible(true);
	}

	/**
	 * Affiche la question secrète et demande la réponse et le nouveau mot de passe.
	 * @param user le nom d'utilisateur
	 * @param question sa question secrète
	 */
	public void showReinitialisation(String user, String question) {
		JPasswordField reponse = new JPasswordField(18);
		JPasswordField nouveau = new JPasswordField(18);
		JPasswordField confirmation = new JPasswordField(18);

		JPanel panel = new JPanel(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(5, 5, 5, 5);
		gbc.anchor = GridBagConstraints.WEST;
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.gridwidth = 2;
		panel.add(new JLabel("Question secrète de " + user + " : " + question), gbc);
		gbc.gridwidth = 1;
		gbc.gridy = 1;
		panel.add(new JLabel("Réponse :"), gbc);
		gbc.gridy = 2;
		panel.add(new JLabel("Nouveau mot de passe :"), gbc);
		gbc.gridy = 3;
		panel.add(new JLabel("Réecrire le mot de passe :"), gbc);
		gbc.gridx = 1;
		gbc.gridy = 1;
		panel.add(reponse, gbc);
		gbc.gridy = 2;
		panel.add(nouveau, gbc);
		gbc.gridy = 3;
		panel.add(confirmation, gbc);

		int choix = JOptionPane.showConfirmDialog(this, panel, "Réinitialiser le mot de passe",
				JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
		if (choix != JOptionPane.OK_OPTION) return;

		String motDePasse = new String(nouveau.getPassword());
		if (!motDePasse.equals(new String(confirmation.getPassword()))) {
			JOptionPane.showMessageDialog(this, "Les deux mots de passe sont différents");
			return;
		}
		viewManager.client.reinitialiseMotDePasse(user, new String(reponse.getPassword()), motDePasse);
	}
}
