package ma.ensetm.onlineexam.listener;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import ma.ensetm.onlineexam.service.ExamenService;
import ma.ensetm.onlineexam.util.Config;

/**
 * RG07 : tâche de fond qui soumet automatiquement les tentatives dont le temps est écoulé,
 * même si le navigateur de l'étudiant est fermé, puis déclenche la correction (BF10, BF11).
 */
@WebListener
public class ExpirationListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(ExpirationListener.class.getName());

    private ScheduledExecutorService planificateur;

    @Override
    public void contextInitialized(ServletContextEvent evt) {
        int intervalle = Math.max(1, Config.getInt("exam.autosubmit.interval.seconds", 10));
        ExamenService service = new ExamenService();
        planificateur = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ose-soumission-automatique");
            t.setDaemon(true);
            return t;
        });
        planificateur.scheduleWithFixedDelay(() -> {
            try {
                int nb = service.soumettreTentativesExpirees();
                if (nb > 0) {
                    LOG.info(nb + " tentative(s) soumise(s) automatiquement (temps écoulé).");
                }
            } catch (Exception e) { // ne jamais laisser la tâche s'arrêter
                LOG.log(Level.WARNING, "Soumission automatique impossible : " + e.getMessage());
            }
        }, 5, intervalle, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent evt) {
        if (planificateur != null) {
            planificateur.shutdownNow();
        }
    }
}
