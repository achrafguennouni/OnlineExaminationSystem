package ma.ensetm.onlineexam.util;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import ma.ensetm.onlineexam.exception.AppException;

/**
 * Limite les essais de connexion échoués par identifiant (BNF01/BNF02).
 * Après {@code maxEchecs} échecs, l'identifiant est bloqué pendant {@code duree}.
 */
public class LimiteurTentatives {

    private static final class Etat {
        int echecs;
        Instant debutBlocage;
    }

    private final int maxEchecs;
    private final Duration duree;
    private final ConcurrentMap<String, Etat> etats = new ConcurrentHashMap<>();

    public LimiteurTentatives(int maxEchecs, Duration duree) {
        this.maxEchecs = maxEchecs;
        this.duree = duree;
    }

    /** Lève une exception 429 si l'identifiant est actuellement bloqué. */
    public void verifier(String cle, Instant maintenant) {
        Etat e = etats.get(cle);
        if (e == null) {
            return;
        }
        synchronized (e) {
            if (e.debutBlocage != null) {
                if (maintenant.isBefore(e.debutBlocage.plus(duree))) {
                    throw AppException.tropDeRequetes(
                            "Trop de tentatives échouées. Réessayez dans quelques minutes.");
                }
                e.debutBlocage = null;
                e.echecs = 0;
            }
        }
    }

    public void echec(String cle, Instant maintenant) {
        Etat e = etats.computeIfAbsent(cle, k -> new Etat());
        synchronized (e) {
            e.echecs++;
            if (e.echecs >= maxEchecs) {
                e.debutBlocage = maintenant;
            }
        }
    }

    public void reussite(String cle) {
        etats.remove(cle);
    }
}
