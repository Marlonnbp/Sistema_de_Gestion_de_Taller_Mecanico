package util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Las contraseñas nunca se guardan en texto plano: se almacena sal + hash PBKDF2. */
public final class Seguridad {

    private static final int ITERACIONES = 120_000;

    private Seguridad() {
    }

    public static String generarSal() {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return Base64.getEncoder().encodeToString(sal);
    }

    public static String hash(String clave, String sal) {
        try {
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), Base64.getDecoder().decode(sal), ITERACIONES, 256);
            byte[] resultado = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(resultado);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No se pudo cifrar la contraseña.", ex);
        }
    }

    public static boolean verificar(String clave, String sal, String hashEsperado) {
        return MessageDigest.isEqual(hash(clave, sal).getBytes(), hashEsperado.getBytes());
    }
}
