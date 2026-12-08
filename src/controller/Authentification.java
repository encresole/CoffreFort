package controller;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import model.Configs;
import model.ServeurStorage;

/**
 * Gère les comptes côté serveur : création, connexion, limitation des tentatives
 * et réinitialisation du mot de passe.
 * <p>
 * Les mots de passe et les réponses secrètes ne sont jamais stockés en clair :
 * ils sont hachés avec PBKDF2 (HMAC-SHA256, 100 000 itérations) et un sel aléatoire.
 * Toutes les méthodes publiques sont {@code synchronized} car elles sont appelées
 * par les threads de plusieurs clients en même temps.
 */
public class Authentification {
	private static final String ALGO_HACHAGE = "PBKDF2WithHmacSHA256";
	private static final int ITERATIONS = 100000;
	private static final int TAILLE_SEL = 16;
	private static final int TAILLE_HASH_BITS = 256;

	ServeurStorage serveurStorage;
	private final HashMap<String, Integer> echecs = new HashMap<String, Integer>();
	private final HashMap<String, Long> finBlocage = new HashMap<String, Long>();
	private final SecureRandom aleatoire = new SecureRandom();

	/**
	 * @param s le stockage du serveur où sont gardés les comptes
	 */
	public Authentification(ServeurStorage s) {
		this.serveurStorage = s;
	}

	/**
	 * Indique si un compte est temporairement bloqué après trop d'essais ratés.
	 * @param user le nom d'utilisateur
	 * @return true si le compte est bloqué
	 */
	public synchronized boolean estBloque(String user) {
		Long fin = finBlocage.get(user);
		return fin != null && System.currentTimeMillis() < fin;
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return le nombre d'essais restants avant le blocage du compte (0 s'il est bloqué)
	 */
	public synchronized int tentativesRestantes(String user) {
		if (estBloque(user)) return 0;
		if (!echecs.containsKey(user)) return Configs.TENTATIVES_MAX;
		return Configs.TENTATIVES_MAX - echecs.get(user);
	}

	/**
	 * Vérifie un mot de passe. Un échec est compté dans la limitation des tentatives,
	 * une réussite remet le compteur à zéro.
	 * @param user le nom d'utilisateur
	 * @param password le mot de passe envoyé par le client
	 * @return true si le mot de passe est le bon
	 */
	public synchronized Boolean ok(String user, String password) {
		boolean reussi = verifie(password, serveurStorage.getPassword(user));
		System.out.println("[Auth] Bon mot de passe : " + reussi);
		if (reussi) {
			echecs.remove(user);
		} else {
			enregistreEchec(user);
		}
		return reussi;
	}

	/**
	 * Compte un essai raté (connexion ou réinitialisation) et bloque le compte
	 * pendant {@link Configs#DUREE_BLOCAGE} au bout de {@link Configs#TENTATIVES_MAX} échecs.
	 * @param user le nom d'utilisateur
	 */
	private void enregistreEchec(String user) {
		int nombre = 1;
		if (echecs.containsKey(user)) nombre = echecs.get(user) + 1;
		echecs.put(user, nombre);

		if (nombre >= Configs.TENTATIVES_MAX) {
			finBlocage.put(user, System.currentTimeMillis() + Configs.DUREE_BLOCAGE);
			echecs.remove(user);
		}
	}

	/**
	 * Crée un compte après avoir vérifié le nom, la force du mot de passe
	 * et la présence de la question secrète.
	 * @param user le nom d'utilisateur
	 * @param password le mot de passe (stocké haché)
	 * @param question la question secrète (stockée en clair, elle est affichée en cas d'oubli)
	 * @param reponse la réponse à la question secrète (stockée hachée)
	 * @return null si le compte est créé, sinon le message d'erreur à afficher
	 */
	public synchronized String addUser(String user, String password, String question, String reponse) {
		if (user.isBlank()) return "Nom d'utilisateur vide";
		if (!motDePasseFort(password)) {
			return "Mot de passe trop faible : 8 caractères minimum avec majuscule, minuscule, chiffre et caractère spécial";
		}
		if (question.isBlank() || reponse.isBlank()) return "La question secrète et sa réponse sont obligatoires";
		// On ne stocke que des hachés : ni le mot de passe ni la réponse ne sont gardés en clair
		String motDePasseHache = hache(password);
		String reponseHachee = hache(normaliseReponse(reponse));
		if (!serveurStorage.addUser(user, motDePasseHache, question.trim(), reponseHachee)) return "Nom d'utilisateur déjà pris";
		return null;
	}

	/**
	 * @param user le nom d'utilisateur
	 * @return la question secrète du compte, ou null si l'utilisateur n'existe pas
	 */
	public synchronized String getQuestion(String user) {
		return serveurStorage.getQuestion(user);
	}

	/**
	 * Change le mot de passe si la réponse à la question secrète est bonne.
	 * Une mauvaise réponse compte comme un essai raté (même limitation que la connexion).
	 * @param user le nom d'utilisateur
	 * @param reponse la réponse donnée par l'utilisateur
	 * @param nouveauMotDePasse le nouveau mot de passe, qui doit être fort
	 * @return null si le mot de passe est changé, sinon le message d'erreur
	 */
	public synchronized String reinitialise(String user, String reponse, String nouveauMotDePasse) {
		if (estBloque(user)) {
			return "Trop de tentatives, réessayez dans " + Configs.DUREE_BLOCAGE / 1000 + " secondes maximum";
		}
		if (!verifie(normaliseReponse(reponse), serveurStorage.getReponse(user))) {
			enregistreEchec(user);
			int restantes = tentativesRestantes(user);
			if (restantes > 0) return "Mauvaise réponse. Tentatives restantes : " + restantes;
			return "Mauvaise réponse. Compte bloqué " + Configs.DUREE_BLOCAGE / 1000 + " secondes";
		}
		if (!motDePasseFort(nouveauMotDePasse)) {
			return "Mot de passe trop faible : 8 caractères minimum avec majuscule, minuscule, chiffre et caractère spécial";
		}
		serveurStorage.updatePassword(user, hache(nouveauMotDePasse));
		echecs.remove(user);
		return null;
	}

	/**
	 * Met la réponse en minuscules sans espaces autour : "Paris " et "paris" sont la même réponse.
	 * @param reponse la réponse brute
	 * @return la réponse normalisée
	 */
	private String normaliseReponse(String reponse) {
		return reponse.trim().toLowerCase();
	}

	/**
	 * Hache un secret avec PBKDF2 et un nouveau sel aléatoire.
	 * @param secret le mot de passe ou la réponse à hacher
	 * @return "sel:hash", les deux en Base64
	 */
	private String hache(String secret) {
		byte[] sel = new byte[TAILLE_SEL];
		aleatoire.nextBytes(sel);
		byte[] hash = pbkdf2(secret, sel);
		return Base64.getEncoder().encodeToString(sel) + ":" + Base64.getEncoder().encodeToString(hash);
	}

	/**
	 * Recalcule le hash d'un secret avec le sel stocké et le compare au hash stocké.
	 * La comparaison se fait en temps constant ({@link java.security.MessageDigest#isEqual}).
	 * @param secret le secret à vérifier
	 * @param stocke la valeur stockée "sel:hash" (peut être null ou vide)
	 * @return true si le secret correspond
	 */
	private boolean verifie(String secret, String stocke) {
		if (stocke == null || !stocke.contains(":")) return false;
		String[] parties = stocke.split(":");
		byte[] sel = Base64.getDecoder().decode(parties[0]);
		byte[] hashAttendu = Base64.getDecoder().decode(parties[1]);
		byte[] hashCalcule = pbkdf2(secret, sel);
		// Comparaison en temps constant : ne révèle pas où les deux hash diffèrent
		return MessageDigest.isEqual(hashAttendu, hashCalcule);
	}

	/**
	 * @param secret le secret à hacher
	 * @param sel le sel
	 * @return le hash PBKDF2 (256 bits)
	 */
	private byte[] pbkdf2(String secret, byte[] sel) {
		try {
			PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(), sel, ITERATIONS, TAILLE_HASH_BITS);
			SecretKeyFactory fabrique = SecretKeyFactory.getInstance(ALGO_HACHAGE);
			return fabrique.generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("PBKDF2 indisponible", e);
		}
	}

	/**
	 * Un mot de passe fort fait au moins 8 caractères et contient une majuscule,
	 * une minuscule, un chiffre et un caractère spécial.
	 * @param password le mot de passe à tester
	 * @return true si le mot de passe est assez fort
	 */
	private boolean motDePasseFort(String password) {
		boolean majuscule = false;
		boolean minuscule = false;
		boolean chiffre = false;
		boolean special = false;
		for (int i = 0; i < password.length(); i++) {
			char c = password.charAt(i);
			if (Character.isUpperCase(c)) {
				majuscule = true;
			} else if (Character.isLowerCase(c)) {
				minuscule = true;
			} else if (Character.isDigit(c)) {
				chiffre = true;
			} else {
				special = true;
			}
		}
		return password.length() >= 8 && majuscule && minuscule && chiffre && special;
	}
}
