package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Code qui protège l'album « Photos masquées » sur le poste du client.
 * <p>
 * Comme pour les mots de passe du serveur, le code n'est jamais enregistré en clair :
 * on garde seulement un sel aléatoire et le hash PBKDF2 du code, dans le dossier
 * {@link Configs#DOSSIER_CLES}.
 */
public class CodeSecret {
	private static final int ITERATIONS = 100000;
	private final Path fichier;

	/**
	 * @param user le nom d'utilisateur
	 */
	public CodeSecret(String user) {
		String base = Base64.getUrlEncoder().withoutPadding().encodeToString(user.getBytes(StandardCharsets.UTF_8));
		fichier = Paths.get(Configs.DOSSIER_CLES, base + ".code");
	}

	/**
	 * @return true si l'utilisateur a déjà choisi un code
	 */
	public boolean existe() {
		return Files.exists(fichier);
	}

	/**
	 * @param code un code proposé
	 * @return true si le code est assez long (au moins 4 caractères)
	 */
	public static boolean valide(String code) {
		return code != null && code.length() >= 4;
	}

	/**
	 * Enregistre un nouveau code (haché avec un sel aléatoire).
	 * @param code le code choisi
	 * @throws IOException si le fichier ne peut pas être écrit
	 */
	public void definir(String code) throws IOException {
		byte[] sel = new byte[16];
		new SecureRandom().nextBytes(sel);
		String contenu = Base64.getEncoder().encodeToString(sel) + ":" + Base64.getEncoder().encodeToString(hache(code, sel));
		Files.createDirectories(fichier.getParent());
		Files.write(fichier, contenu.getBytes(StandardCharsets.UTF_8));
	}

	/**
	 * @param code le code tapé par l'utilisateur
	 * @return true si c'est le bon code
	 */
	public boolean verifier(String code) {
		try {
			String[] parties = new String(Files.readAllBytes(fichier), StandardCharsets.UTF_8).trim().split(":");
			byte[] sel = Base64.getDecoder().decode(parties[0]);
			byte[] attendu = Base64.getDecoder().decode(parties[1]);
			return MessageDigest.isEqual(attendu, hache(code, sel));
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	/**
	 * @param code le code
	 * @param sel le sel
	 * @return le hash PBKDF2 du code
	 */
	private static byte[] hache(String code, byte[] sel) {
		try {
			PBEKeySpec spec = new PBEKeySpec(code.toCharArray(), sel, ITERATIONS, 256);
			return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("PBKDF2 indisponible", e);
		}
	}
}
