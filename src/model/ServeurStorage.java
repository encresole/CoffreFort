package model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import controller.Erreur;

public class ServeurStorage {

	private HashMap<String, String> user_password = new HashMap<String, String>();
	private HashMap<Integer, Connexion> connexions = new HashMap<Integer, Connexion>();
	private int nextId = 1;
	private HashMap<String, HashMap<String, String>> fichiers = new HashMap<String, HashMap<String, String>>();
	// Pour les fichiers partagés : user -> nom du fichier -> clé AES du fichier chiffrée avec la clé RSA du user
	private HashMap<String, HashMap<String, String>> clesPartage = new HashMap<String, HashMap<String, String>>();
	// Clé publique RSA de chaque utilisateur (en Base64), envoyée par son client à la connexion
	private HashMap<String, String> clesPubliques = new HashMap<String, String>();

	public synchronized Boolean containsUser(String user) {
		return user_password.containsKey(user);
	}


	public synchronized boolean addUser(String user, String password) {
		return user_password.putIfAbsent(user, password) == null;
	}

	public synchronized void removeUser(String user) {
		if (!containsUser(user)) {new Erreur("On ne peut pas supprimer un user qui n'existe pas"); return;}
		System.out.println("[Serveur] Utilisateur supprimé");
		user_password.remove(user);
	}

	public synchronized void updatePassword(String user, String newPassword) {
		if (!containsUser(user)) {new Erreur("L'utilisateur n'existe pas encore, on ne peut donc pas changer son mot de passe"); return;}
		user_password.put(user, newPassword);
		System.out.println("[Serveur] Mot de passe modifié");
	}


	public synchronized String getPassword(String user) {
		if (!containsUser(user)) return "";
		System.out.println("[Serveur] Utilisateur trouvé");
		return user_password.get(user);
	}

	public synchronized Connexion getConnexion(Integer id) {
		return connexions.get(id);
	}

	public synchronized void removeConnexion(Integer id) {
		connexions.remove(id);
	}

	public synchronized Integer addConnexion(Connexion connexion) {
		this.connexions.put(nextId, connexion);
		nextId++;
		return nextId - 1;
	}

	// Toutes les connexions ouvertes sur le compte "user" (il peut être connecté plusieurs fois)
	public synchronized ArrayList<Connexion> getConnexionsDe(String user) {
		ArrayList<Connexion> resultat = new ArrayList<Connexion>();
		for (Connexion connexion : connexions.values()) {
			if (user.equals(connexion.getUser())) {
				resultat.add(connexion);
			}
		}
		return resultat;
	}

	// Ajoute (ou remplace) un fichier si le quota de l'utilisateur le permet.
	// clePartage vaut null pour un fichier normal.
	// Renvoie false si le quota serait dépassé (dans ce cas rien n'est ajouté).
	public synchronized boolean addFichier(String user, String nom, String contenu, String clePartage) {
		fichiers.putIfAbsent(user, new HashMap<String, String>());
		clesPartage.putIfAbsent(user, new HashMap<String, String>());

		long tailleApres = tailleUtilisee(user) + tailleDecodee(contenu);
		String ancien = fichiers.get(user).get(nom);
		if (ancien != null) {
			// Le fichier remplace un fichier du même nom : on ne compte pas l'ancien
			tailleApres = tailleApres - tailleDecodee(ancien);
		}
		if (tailleApres > Configs.QUOTA) {
			return false;
		}

		fichiers.get(user).put(nom, contenu);
		if (clePartage == null) {
			clesPartage.get(user).remove(nom);
		} else {
			clesPartage.get(user).put(nom, clePartage);
		}
		return true;
	}

	// Nombre d'octets stockés par l'utilisateur
	public synchronized long tailleUtilisee(String user) {
		long total = 0;
		if (fichiers.containsKey(user)) {
			for (String contenu : fichiers.get(user).values()) {
				total = total + tailleDecodee(contenu);
			}
		}
		return total;
	}

	// Taille en octets d'un contenu encodé en Base64 (4 caractères = 3 octets)
	private long tailleDecodee(String base64) {
		long taille = base64.length() / 4 * 3;
		if (base64.endsWith("==")) {
			taille = taille - 2;
		} else if (base64.endsWith("=")) {
			taille = taille - 1;
		}
		return taille;
	}

	public synchronized String getFichier(String user, String nom) {
		if (!fichiers.containsKey(user)) return null;
		return fichiers.get(user).get(nom);
	}

	// Renvoie la clé chiffrée d'un fichier partagé, ou null si ce n'est pas un fichier partagé
	public synchronized String getClePartage(String user, String nom) {
		if (!clesPartage.containsKey(user)) return null;
		return clesPartage.get(user).get(nom);
	}

	public synchronized Set<String> getNomsFichiers(String user) {
		if (!fichiers.containsKey(user)) return Set.of();
		return Set.copyOf(fichiers.get(user).keySet());
	}

	public synchronized void removeFichier(String user, String nom) {
		if (fichiers.containsKey(user)) fichiers.get(user).remove(nom);
		if (clesPartage.containsKey(user)) clesPartage.get(user).remove(nom);
	}

	public synchronized void setClePublique(String user, String clePublique) {
		clesPubliques.put(user, clePublique);
	}

	public synchronized String getClePublique(String user) {
		return clesPubliques.get(user);
	}

}
