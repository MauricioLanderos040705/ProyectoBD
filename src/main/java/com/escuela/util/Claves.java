package com.escuela.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Claves {

    private static final int ITERACIONES = 600_000;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private Claves() {
    }

    public static String generarHash(String clave) {
        if (clave == null || clave.isBlank() || clave.length() < 8 || clave.length() > 128) {
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 128 caracteres.");
        }
        byte[] sal = new byte[16];
        ALEATORIO.nextBytes(sal);
        byte[] hash = calcular(clave, sal, ITERACIONES);
        return "pbkdf2_sha256$" + ITERACIONES + "$" + Base64.getEncoder().encodeToString(sal)
                + "$" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verificar(String clave, String almacenado) {
        if (clave == null || clave.length() > 128 || almacenado == null) {
            return false;
        }
        try {
            String[] partes = almacenado.split("\\$");
            if (partes.length != 4 || !partes[0].equals("pbkdf2_sha256")) {
                return false;
            }
            int iteraciones = Integer.parseInt(partes[1]);
            if (iteraciones < ITERACIONES || iteraciones > 2_000_000) {
                return false;
            }
            byte[] sal = Base64.getDecoder().decode(partes[2]);
            byte[] esperado = Base64.getDecoder().decode(partes[3]);
            if (sal.length != 16 || esperado.length != 32) {
                return false;
            }
            return MessageDigest.isEqual(esperado, calcular(clave, sal, iteraciones));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] calcular(String clave, byte[] sal, int iteraciones) {
        PBEKeySpec datos = new PBEKeySpec(clave.toCharArray(), sal, iteraciones, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(datos).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo proteger la contraseña.", e);
        } finally {
            datos.clearPassword();
        }
    }
}
