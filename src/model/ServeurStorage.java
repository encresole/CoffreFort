package model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Set;

import controller.Erreur;

/**
 * Toutes les données du serveur, gardées en mémoire : comptes (mots de passe hachés),
 * connexions ouvertes, fichiers chiffrés, clés de partage et clés publiques.
 * <p>
 * Toutes les méthodes publiques sont {@code synchronized} car plusieurs threads
 * clients y accèdent en même temps.
 */
public class ServeurStorage {

	// Mot de passe haché de chaque utilisateur ("sel:hash"), jamais le mot de passe en clair
	private HashMap<String, String> user_password = new HashMap<String, String>();
	// Question secrète de chaque utilisateur (en clair) et réponse hachée
	private HashMap<String, String> questions = new HashMap<String, String>();
	private HashMap<String, String> reponses = new HashMap<String, String>();
	private HashMap<Integer, Connexion> connexions = new HashMap<Integer, Connexion>();
	private int nextId = 1;
	private HashMap<String, HashMap<String, String>> fichiers = new HashMap<String, HashMap<String, String>>();
	// Pour les fichiers partagés : user -> nom du fichier -> clé AES du fichier chiffrée avec la clé RSA du user
	private HashMap<String, HashMap<String, String>> clesPartage = new HashMap<String, HashMap<String, String>>();
	// Clé publique RSA de chaque utilisateur (en Base64), envoyée par son client à la connexion
	private HashMap<String, String> clesPubliques = new HashMap<String, String>();

	/**
	 * @param user le nom d'utilisateur
	 * @return true si le compte existe
	 */
	public synchronized Boolean containsUser(String user) {
		return user_password.containsKey(user);
	}


	/**
	 * Ajoute un compte s'il n'existe pas déjà.
	 * @param user le nom d'utilisateur
	 * @param motDePasseHache le mot de passe haché ("sel:hash")
	 * @param question la question secrète
	 * @param reponseHachee la réponse secrète hachée
	 * @return false si le nom est déjà pris
	 */
	public synchronized boolean addUser(String user, String motDePasseHache, String question, String reponseHachee) {
		if (user_password.containsKey(user)) return false;
		user_password.put(user, motDePasseHache);
		questions.put(user, question);
		reponses.put(user, reponseHachee);
		return true;
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return sa question secrète, ou null
	 */
	public synchronized String getQuestion(String user) {
		return questions.get(user);
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return sa réponse secrète hachée, ou null
	 */
	public synchronized String getReponse(String user) {
		return reponses.get(user);
	}

	/**
	 * Supprime un compte.
	 * @param user le nom d'utilisateur
	 */
	public synchronized void removeUser(String user) {
		if (!containsUser(user)) {new Erreur("On ne peut pas supprimer un user qui n'existe pas"); return;}
		System.out.println("[Serveur] Utilisateur supprimé");
		user_password.remove(user);
		questions.remove(user);
		reponses.remove(user);
	}

	/**
	 * Remplace le mot de passe d'un compte.
	 * @param user le nom d'utilisateur
	 * @param newPassword le nouveau mot de passe haché
	 */
	public synchronized void updatePassword(String user, String newPassword) {
		if (!containsUser(user)) {new Erreur("L'utilisateur n'existe pas encore, on ne peut donc pas changer son mot de passe"); return;}
		user_password.put(user, newPassword);
		System.out.println("[Serveur] Mot de passe modifié");
	}


	/**
	 * @param user le nom d'utilisateur
	 * @return le mot de passe haché, ou "" si le compte n'existe pas
	 */
	public synchronized String getPassword(String user) {
		if (!containsUser(user)) return "";
		System.out.println("[Serveur] Utilisateur trouvé");
		return user_password.get(user);
	}

	/**
	 * @param id l'identifiant de la connexion
	 * @return la connexion, ou null
	 */
	public synchronized Connexion getConnexion(Integer id) {
		return connexions.get(id);
	}

	/**
	 * @param id l'identifiant de la connexion fermée
	 */
	public synchronized void removeConnexion(Integer id) {
		connexions.remove(id);
	}

	/**
	 * Enregistre une nouvelle connexion.
	 * @param connexion la connexion
	 * @return l'identifiant donné à la connexion
	 */
	public synchronized Integer addConnexion(Connexion connexion) {
		this.connexions.put(nextId, connexion);
		nextId++;
		return nextId - 1;
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return toutes les connexions ouvertes sur ce compte (il peut être connecté plusieurs fois)
	 */
	public synchronized ArrayList<Connexion> getConnexionsDe(String user) {
		ArrayList<Connexion> resultat = new ArrayList<Connexion>();
		for (Connexion connexion : connexions.values()) {
			if (user.equals(connexion.getUser())) {
				resultat.add(connexion);
			}
		}
		return resultat;
	}

	/**
	 * Cherche les comptes dont le nom contient un texte, pour proposer des destinataires
	 * de partage. Les noms qui commencent par le texte passent en premier.
	 * @param recherche le texte tapé (vide = les premiers comptes par ordre alphabétique)
	 * @param exclu un nom à ne pas proposer (l'utilisateur qui cherche)
	 * @param max le nombre maximum de résultats
	 * @return les noms trouvés, triés
	 */
	public synchronized ArrayList<String> chercheUtilisateurs(String recherche, String exclu, int max) {
		ArrayList<String> debut = new ArrayList<String>();
		ArrayList<String> milieu = new ArrayList<String>();
		for (String user : new java.util.TreeSet<String>(user_password.keySet())) {
			if (user.equals(exclu)) continue;
			if (user.startsWith(recherche)) {
				debut.add(user);
			} else if (user.contains(recherche)) {
				milieu.add(user);
			}
		}
		debut.addAll(milieu);
		return new ArrayList<String>(debut.subList(0, Math.min(max, debut.size())));
	}

	/**
	 * Ajoute ou remplace un fichier si le quota de l'utilisateur le permet.
	 * Remplacer un fichier ne compte que la différence de taille.
	 * @param user le propriétaire
	 * @param nom le nom du fichier
	 * @param contenu le contenu chiffré, en Base64
	 * @param clePartage la clé chiffrée pour un fichier partagé, null pour un fichier normal
	 * @return false si le quota serait dépassé (rien n'est ajouté)
	 */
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

	/**
	 * @param user le nom d'utilisateur
	 * @return le nombre d'octets stockés par l'utilisateur
	 */
	public synchronized long tailleUtilisee(String user) {
		long total = 0;
		if (fichiers.containsKey(user)) {
			for (String contenu : fichiers.get(user).values()) {
				total = total + tailleDecodee(contenu);
			}
		}
		return total;
	}

	/**
	 * @param base64 un contenu encodé en Base64
	 * @return sa taille en octets une fois décodé (4 caractères = 3 octets)
	 */
	private long tailleDecodee(String base64) {
		long taille = base64.length() / 4 * 3;
		if (base64.endsWith("==")) {
			taille = taille - 2;
		} else if (base64.endsWith("=")) {
			taille = taille - 1;
		}
		return taille;
	}

	/**
	 * @param user le propriétaire
	 * @param nom le nom du fichier
	 * @return le contenu chiffré en Base64, ou null s'il n'existe pas
	 */
	public synchronized String getFichier(String user, String nom) {
		if (!fichiers.containsKey(user)) return null;
		return fichiers.get(user).get(nom);
	}

	/**
	 * @param user le propriétaire
	 * @param nom le nom du fichier
	 * @return la clé chiffrée d'un fichier partagé, ou null si ce n'est pas un fichier partagé
	 */
	public synchronized String getClePartage(String user, String nom) {
		if (!clesPartage.containsKey(user)) return null;
		return clesPartage.get(user).get(nom);
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return les noms de ses fichiers
	 */
	public synchronized Set<String> getNomsFichiers(String user) {
		if (!fichiers.containsKey(user)) return Set.of();
		return Set.copyOf(fichiers.get(user).keySet());
	}

	/**
	 * Supprime un fichier de l'utilisateur (s'il existe).
	 * @param user le propriétaire
	 * @param nom le nom du fichier
	 */
	public synchronized void removeFichier(String user, String nom) {
		if (fichiers.containsKey(user)) fichiers.get(user).remove(nom);
		if (clesPartage.containsKey(user)) clesPartage.get(user).remove(nom);
	}

	/**
	 * @param user le nom d'utilisateur
	 * @param clePublique sa clé publique RSA, en Base64
	 */
	public synchronized void setClePublique(String user, String clePublique) {
		clesPubliques.put(user, clePublique);
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return sa clé publique RSA en Base64, ou null s'il ne s'est jamais connecté
	 */
	public synchronized String getClePublique(String user) {
		return clesPubliques.get(user);
	}

}
