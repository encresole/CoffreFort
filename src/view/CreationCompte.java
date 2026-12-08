package view;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

import controller.Erreur;

/**
 * Formulaire de création de compte : nom, mot de passe (deux fois),
 * question secrète et sa réponse (pour réinitialiser le mot de passe en cas d'oubli).
 */
public class CreationCompte  extends JPanel{
	private static final long serialVersionUID = 1L;
	
	JLabel indicationUsername = new JLabel("Nom d'utilisateur :");
	JLabel indicationMotDePasse = new JLabel("Mot de passe :");
	JLabel indicationConfirmationMotDePasse = new JLabel("Réecrire le mot de passe :");
	JLabel indicationQuestion = new JLabel("Question secrète :");
	JLabel indicationReponse = new JLabel("Réponse :");

	JTextField username = new JTextField(18);
	JPasswordField password = new JPasswordField(18);
	JPasswordField confirm = new JPasswordField(18);
	// Servent à réinitialiser le mot de passe en cas d'oubli
	JTextField question = new JTextField(18);
	JPasswordField reponse = new JPasswordField(18);
	
	JPanel actions = new JPanel();
	JButton valider = new JButton("Valider la création");
	JButton retour = new JButton("Retour");
	
	/**
	 * @param viewManager la fenêtre du client
	 */
	public CreationCompte(ViewManager viewManager) {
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
		gbc.gridy = 2;
		formulaire.add(indicationConfirmationMotDePasse, gbc);
		gbc.gridy = 3;
		formulaire.add(indicationQuestion, gbc);
		gbc.gridy = 4;
		formulaire.add(indicationReponse, gbc);

		gbc.gridx = 1;
		gbc.gridy = 0;
		formulaire.add(username, gbc);
		gbc.gridy = 1;
		formulaire.add(password, gbc);
		gbc.gridy = 2;
		formulaire.add(confirm, gbc);
		gbc.gridy = 3;
		formulaire.add(question, gbc);
		gbc.gridy = 4;
		formulaire.add(reponse, gbc);
		this.add(formulaire, BorderLayout.CENTER);

		valider.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				String motDePasse = new String(password.getPassword());
				String textReponse = new String(reponse.getPassword());
				if (!motDePasse.equals(new String(confirm.getPassword()))) {
					new Erreur("Mot de passe différent de la validation");
				} else if (question.getText().isBlank() || textReponse.isBlank()) {
					new Erreur("La question secrète et sa réponse sont obligatoires");
				} else {
					viewManager.client.creationCompte(username.getText().toLowerCase().trim(), motDePasse,
							question.getText().trim(), textReponse);
				}
			}
		});
		retour.addActionListener(e -> viewManager.showFenetrePrincipale());
		actions.add(valider, BorderLayout.SOUTH);
		actions.add(retour, BorderLayout.SOUTH);
		
		this.add(actions, BorderLayout.SOUTH);
	}
}
