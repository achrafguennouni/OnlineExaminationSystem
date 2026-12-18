package ma.ensetm.onlineexam.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Lecture de la configuration (BNF01 : aucun mot de passe en dur dans le code).
 * Ordre de priorité : variable d'environnement (ex. DB_PASSWORD) > propriété système (-Ddb.password=...)
 * > local.properties (non versionné) > application.properties (valeurs par défaut).
 */
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        charger("application.properties");
        charger("local.properties");
    }

    private Config() {
    }

    private static void charger(String nom) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(nom)) {
            if (in != null) {
                PROPS.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static String get(String cle, String defaut) {
        String env = System.getenv(cle.toUpperCase().replace('.', '_'));
        if (env != null && !env.isBlank()) {
            return env;
        }
        String sys = System.getProperty(cle);
        if (sys != null) {
            return sys;
        }
        return PROPS.getProperty(cle, defaut);
    }

    public static int getInt(String cle, int defaut) {
        try {
            return Integer.parseInt(get(cle, String.valueOf(defaut)).trim());
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    public static boolean getBoolean(String cle, boolean defaut) {
        return Boolean.parseBoolean(get(cle, String.valueOf(defaut)).trim());
    }
}
