'use strict';
/* Espace étudiant : examens disponibles (BF07) avec programmation, passage chronométré (BF08 à BF10) pour les
   QCM, Vrai/Faux et questions ouvertes, surveillance annoncée (BF15, RG15), résultats et copies corrigées (BF13). */

OSE.espaces.etudiant = {
    libelle: 'Espace étudiant',
    onglets: [
        { id: 'examens', titre: 'Mes examens', icone: 'examen', description: 'Examens ouverts et à venir.', rendre: rendreExamensDisponibles },
        { id: 'resultats', titre: 'Mes résultats', icone: 'trophee', description: 'Vos notes et vos copies corrigées.', rendre: rendreMesResultats }
    ]
};

function rendreExamensDisponibles(zone) {
    zone.append(squelette(3));
    (async () => {
        try {
            const [examens, resultats] = await Promise.all([api('GET', '/api/examens'), api('GET', '/api/resultats')]);
            vider(zone);
            const ouverts = examens.filter(e => e.etatAcces === 'OUVERT');
            const notes = resultats.filter(r => r.score !== null);
            const moyenne = notes.length ? notes.reduce((a, r) => a + (r.bareme ? 20 * r.score / r.bareme : 0), 0) / notes.length : null;
            zone.append(h('div', { class: 'stats' },
                carteStat('lecture', 'Examens ouverts', ouverts.length, ouverts.filter(e => e.peutDemarrer).length + ' à passer maintenant', 'vert'),
                carteStat('calendrier', 'À venir', examens.filter(e => e.etatAcces === 'A_VENIR').length, 'programmés par vos enseignants'),
                carteStat('copie', 'Examens passés', resultats.length, resultats.filter(r => r.statut === 'EN_CORRECTION').length + ' en attente de correction', 'violet'),
                carteStat('trophee', 'Ma moyenne', moyenne === null ? '—' : nombre(moyenne), notes.length + ' note(s)', 'orange', moyenne === null ? null : '/ 20')));
            const enCours = examens.find(e => e.tentativeEnCoursId);
            if (enCours) {
                zone.append(h('div', { class: 'encart alerte' }, icone('horloge'),
                    h('div', {}, h('strong', {}, 'Examen en cours : ' + enCours.titre + '. '), 'Le chronomètre continue de s\'écouler.'),
                    bouton('Reprendre', () => lancer(enCours), 'petit', 'lecture')));
            }
            const trie = examens.slice().sort((a, b) => ordre(a) - ordre(b));
            zone.append(carte('Examens disponibles', 'Les examens publiés par vos enseignants, ouverts ou programmés.', null,
                trie.length ? h('div', { class: 'cartes-examens' }, trie.map(carteExamen))
                    : etatVide('examen', 'Aucun examen pour le moment', 'Les examens publiés par vos enseignants apparaîtront ici.')));
        } catch (e) { vider(zone); gererErreur(e); }
    })();

    function ordre(e) { return e.tentativeEnCoursId ? 0 : e.etatAcces === 'OUVERT' ? (e.peutDemarrer ? 1 : 3) : 2; }

    function carteExamen(e) {
        let action;
        if (e.tentativeEnCoursId) action = bouton('Reprendre', () => lancer(e), '', 'lecture');
        else if (e.etatAcces === 'A_VENIR') action = h('span', { class: 'badge bleu' }, icone('calendrier'), 'Ouvre le ' + dateFr(e.dateOuverture));
        else if (e.peutDemarrer) action = bouton('Commencer', () => lancer(e), '', 'lecture');
        else if (e.etatAcces === 'FERME') action = badge('Fermé', '', 'cadenas');
        else action = badge('Déjà passé', 'vert', 'succes');
        return h('article', { class: 'carte-examen' },
            h('div', { class: 'haut' }, h('div', {}, h('h3', {}, e.titre), h('div', { class: 'enseignant' }, icone('utilisateur', 'sm'), e.enseignantNom)),
                badgeStatut(e.tentativeEnCoursId ? 'EN_COURS' : e.etatAcces)),
            h('div', { class: 'infos' },
                h('div', {}, h('strong', {}, e.dureeMinutes + ' min'), h('span', {}, 'Durée')),
                h('div', {}, h('strong', {}, String(e.nbQuestions)), h('span', {}, 'Questions')),
                h('div', {}, h('strong', {}, nombre(e.bareme)), h('span', {}, 'Points'))),
            (e.dateOuverture || e.dateFermeture) ? h('div', { class: 'periode' }, icone('calendrier', 'sm'), periodeEtudiant(e)) : null,
            h('div', { class: 'bas' },
                h('div', { class: 'actions' },
                    e.surveillanceActive ? badge('Surveillé', 'violet', 'bouclier') : null,
                    h('span', { class: 'muet petit-texte' }, 'Tentatives : ' + e.tentativesUtilisees + ' / ' + e.maxTentatives)),
                action));
    }

    function periodeEtudiant(e) {
        if (e.dateOuverture && e.dateFermeture) return dateFr(e.dateOuverture) + ' → ' + dateFr(e.dateFermeture);
        if (e.dateFermeture) return 'Jusqu\'au ' + dateFr(e.dateFermeture);
        return 'À partir du ' + dateFr(e.dateOuverture);
    }
}

/** Fenêtre d'information avant de commencer (RG15 : la surveillance est annoncée AVANT l'examen). */
async function lancer(e) {
    const reprise = !!e.tentativeEnCoursId;
    const consentement = h('input', { type: 'checkbox' });
    const contenu = h('div', {},
        h('ul', { class: 'liste-infos' },
            h('li', {}, icone('horloge'), 'Durée : ' + e.dureeMinutes + ' minutes' + (e.dateFermeture ? ' (au plus tard jusqu\'au ' + dateFr(e.dateFermeture) + ')' : '')),
            h('li', {}, icone('liste'), e.nbQuestions + ' question(s) · ' + nombre(e.bareme) + ' points'),
            h('li', {}, icone('valider'), 'Chaque réponse est enregistrée automatiquement.'),
            h('li', {}, icone('sablier'), 'À la fin du temps imparti, vos réponses sont soumises automatiquement.')),
        reprise ? h('div', { class: 'encart alerte' }, icone('horloge'), 'Vous reprenez une tentative en cours : le chronomètre a continué de s\'écouler.') : null,
        e.surveillanceActive ? h('div', {},
            h('div', { class: 'encart' }, icone('bouclier'), h('div', {}, h('strong', {}, 'Examen surveillé. '), e.messageSurveillance)),
            h('label', { class: 'consentement' }, consentement, 'J\'ai pris connaissance des conditions de surveillance et je passe l\'examen en plein écran.')) : null);
    const ok = await modale({
        titre: reprise ? 'Reprendre l\'examen' : 'Commencer l\'examen', sousTitre: e.titre, icone: e.surveillanceActive ? 'bouclier' : 'lecture', contenu,
        actions: [{ texte: 'Annuler', style: 'secondaire', valeur: false },
            { texte: reprise ? 'Reprendre' : 'Commencer maintenant', icone: e.surveillanceActive ? 'pleinEcran' : 'lecture', valeur: true,
                verifier: () => {
                    if (e.surveillanceActive && !consentement.checked) { toast('Veuillez confirmer avoir pris connaissance de la surveillance.', 'erreur'); return false; }
                    return true;
                },
                avant: () => { if (e.surveillanceActive) demanderPleinEcran(); } }]
    });
    if (ok) passerExamen(e.id);
}

function demanderPleinEcran() {
    const el = document.documentElement;
    try {
        const p = el.requestFullscreen ? el.requestFullscreen() : (el.webkitRequestFullscreen ? el.webkitRequestFullscreen() : null);
        if (p && p.catch) p.catch(() => { /* refus du navigateur : signalé comme sortie du plein écran */ });
    } catch (err) { /* navigateur sans API plein écran */ }
}

function estPleinEcran() { return !!(document.fullscreenElement || document.webkitFullscreenElement); }

function rendreMesResultats(zone) {
    zone.append(squelette(3));
    (async () => {
        try {
            const res = await api('GET', '/api/resultats');
            vider(zone);
            const notes = res.filter(r => r.score !== null);
            const pct = notes.map(r => r.bareme ? 100 * r.score / r.bareme : 0);
            zone.append(h('div', { class: 'stats' },
                carteStat('copie', 'Copies', res.length, notes.length + ' notée(s)'),
                carteStat('trophee', 'Meilleure note', pct.length ? nombre(Math.max(...pct) / 5) : '—', null, 'vert', pct.length ? '/ 20' : null),
                carteStat('pourcentage', 'Moyenne', pct.length ? nombre(pct.reduce((a, b) => a + b, 0) / pct.length / 5) : '—', null, 'violet', pct.length ? '/ 20' : null),
                carteStat('sablier', 'En attente de correction', res.filter(r => r.statut === 'EN_CORRECTION').length, 'questions ouvertes', 'orange')));
            zone.append(carte('Mes résultats', 'Seuls vos propres résultats sont visibles.', null, tableau([
                { titre: 'Examen', rendu: r => h('div', { class: 'principal-cellule' }, r.examenTitre) },
                { titre: 'Passé le', rendu: r => dateFr(r.debut) },
                { titre: 'Statut', rendu: r => badgeStatut(r.statut) },
                { titre: 'Note', classe: 'num', rendu: r => r.score === null
                    ? h('span', { class: 'muet' }, r.statut === 'EN_CORRECTION' ? 'En attente de correction' : '—')
                    : h('span', { class: 'gras' }, nombre(r.score) + ' / ' + nombre(r.bareme)) },
                { titre: '', rendu: r => r.statut === 'CORRIGEE' ? h('div', { class: 'actions fin' }, bouton('Ma copie', () => voirMaCopie(r.tentativeId), 'secondaire petit', 'oeil')) : null }
            ], res, 'Vous n\'avez encore passé aucun examen.', 'trophee')));
        } catch (e) { vider(zone); gererErreur(e); }
    })();
}

async function voirMaCopie(tentativeId) {
    let c;
    try { c = await api('GET', '/api/resultats/tentative/' + tentativeId); } catch (e) { gererErreur(e); return; }
    const items = c.items.map((it, i) => {
        const q = it.question;
        const plein = it.pointsObtenus !== null && it.pointsObtenus >= q.points;
        return h('div', { class: 'copie-item' },
            h('div', { class: 'entete-question' }, h('div', { class: 'actions' }, h('span', { class: 'gras' }, 'Question ' + (i + 1)), badgeType(q.type)),
                badge(nombre(it.pointsObtenus) + ' / ' + nombre(q.points) + ' pt', plein ? 'vert' : (it.pointsObtenus > 0 ? 'orange' : 'rouge'))),
            h('div', { class: 'enonce' }, q.enonce),
            h('div', { class: 'reponse' }, q.type === 'OUVERTE' ? (it.reponseTexte && it.reponseTexte.trim() ? it.reponseTexte : h('em', {}, 'Aucune réponse'))
                : (it.choixTexte ? 'Votre réponse : ' + it.choixTexte : h('em', {}, 'Sans réponse'))),
            it.commentaire ? h('div', { class: 'commentaire' }, h('strong', {}, 'Commentaire de l\'enseignant : '), it.commentaire) : null);
    });
    await modale({ titre: 'Ma copie · ' + c.examen.titre, sousTitre: 'Note : ' + nombre(c.tentative.score) + ' / ' + nombre(c.tentative.bareme),
        icone: 'copie', taille: 'large', contenu: h('div', {}, items), actions: [{ texte: 'Fermer', style: 'secondaire' }] });
}

/** Écran de passage d'examen : le chronomètre est informatif, le serveur reste l'autorité (RG06, RG07). */
async function passerExamen(examenId) {
    let etat;
    try {
        etat = await api('POST', '/api/tentatives/demarrer', { examenId });
    } catch (e) {
        if (estPleinEcran() && document.exitFullscreen) document.exitFullscreen().catch(() => {});
        gererErreur(e);
        return;
    }

    const racine = document.getElementById('app');
    vider(racine);
    document.title = etat.examenTitre + ' · Examen en cours';

    const reponses = Object.assign({}, etat.reponses); // questionId -> choixId
    const textes = Object.assign({}, etat.textes || {}); // questionId -> texte
    const total = etat.questions.length;
    const fin = performance.now() + etat.secondesRestantes * 1000;
    const surveillance = !!etat.surveillanceActive;
    let termine = false;
    let minuterie = null;
    let nbAlertes = etat.nbAlertes || 0;
    let voilePleinEcran = null;

    const chrono = h('div', { class: 'chrono', role: 'timer', 'aria-live': 'off' });
    const barre = h('div');
    const compteur = h('span');
    const alertes = h('span', { class: 'compteur-alertes' });
    const navigation = h('div', { class: 'navigateur' });
    const blocs = h('div');
    const boutonsNav = {};

    function estRepondue(q) { return q.type === 'OUVERTE' ? !!(textes[q.id] && textes[q.id].trim()) : reponses[q.id] !== undefined; }

    function majProgression() {
        const n = etat.questions.filter(estRepondue).length;
        compteur.textContent = n + ' / ' + total + ' question(s) répondue(s)';
        barre.style.width = (total ? (100 * n / total) : 0) + '%';
        etat.questions.forEach(q => boutonsNav[q.id].classList.toggle('repondue', estRepondue(q)));
    }

    function majAlertes() {
        vider(alertes);
        alertes.append(icone('bouclier', 'sm'), nbAlertes ? nbAlertes + ' alerte(s)' : 'Surveillé');
    }

    function formater(sec) {
        const hres = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), r = sec % 60;
        const mm = String(m).padStart(2, '0') + ':' + String(r).padStart(2, '0');
        return hres ? hres + ':' + mm : mm;
    }

    function tic() {
        const restant = Math.max(0, Math.ceil((fin - performance.now()) / 1000));
        vider(chrono);
        chrono.append(icone('horloge'), formater(restant));
        chrono.className = 'chrono' + (restant <= 60 ? ' alerte' : restant <= 300 ? ' attention' : '');
        if (restant === 300) toast('Plus que 5 minutes.', 'info');
        if (restant <= 0 && !termine) soumettre(true);
    }

    function tentativeCloturee(e) {
        termine = true;
        clearInterval(minuterie);
        toast(e.message, 'erreur');
        afficherFin(null);
    }

    async function choisir(question, choix) {
        reponses[question.id] = choix.id;
        majProgression();
        try {
            await api('POST', '/api/tentatives/' + etat.tentativeId + '/repondre', { questionId: question.id, choixId: choix.id });
        } catch (e) {
            if (e.status === 409) tentativeCloturee(e); else gererErreur(e);
        }
    }

    const minuteriesTexte = {};
    function ecrire(question, valeur, etatSauvegarde) {
        textes[question.id] = valeur;
        majProgression();
        clearTimeout(minuteriesTexte[question.id]);
        etatSauvegarde.textContent = 'Enregistrement…';
        minuteriesTexte[question.id] = setTimeout(async () => {
            try {
                await api('POST', '/api/tentatives/' + etat.tentativeId + '/repondre', { questionId: question.id, texte: valeur });
                vider(etatSauvegarde);
                etatSauvegarde.append(h('span', { class: 'ok' }, icone('valider', 'sm'), 'Enregistré à ' + new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })));
            } catch (e) {
                etatSauvegarde.textContent = 'Non enregistré';
                if (e.status === 409) tentativeCloturee(e); else gererErreur(e);
            }
        }, 800);
    }

    /* ---------------- Surveillance (BF15) : changements d'onglet et sorties du plein écran */
    async function signaler(type) {
        if (termine || !surveillance) return;
        nbAlertes++;
        majAlertes();
        try {
            const r = await api('POST', '/api/tentatives/' + etat.tentativeId + '/evenement', { type });
            nbAlertes = r.nbAlertes;
            majAlertes();
        } catch (e) { if (e.status === 401) gererErreur(e); }
    }
    function surVisibilite() {
        if (document.visibilityState === 'hidden') signaler('CHANGEMENT_ONGLET');
        else if (!termine && surveillance) toast('Changement d\'onglet détecté et enregistré.', 'erreur');
    }
    function surPleinEcran() {
        if (termine || !surveillance) return;
        if (!estPleinEcran()) { signaler('SORTIE_PLEIN_ECRAN'); montrerVoilePleinEcran(); }
        else if (voilePleinEcran) { voilePleinEcran.remove(); voilePleinEcran = null; }
    }
    function montrerVoilePleinEcran() {
        if (voilePleinEcran || !(document.fullscreenEnabled || document.webkitFullscreenEnabled)) return;
        voilePleinEcran = h('div', { class: 'alerte-plein-ecran', role: 'alertdialog', 'aria-modal': 'true' },
            h('div', { class: 'modale' },
                h('div', { class: 'pastille' }, icone('pleinEcran', 'xl')),
                h('h2', {}, 'Vous avez quitté le plein écran'),
                h('p', { class: 'muet' }, 'Cet événement a été enregistré et sera visible par votre enseignant. Revenez en plein écran pour continuer l\'examen. Le chronomètre continue de s\'écouler.'),
                bouton('Revenir en plein écran', () => demanderPleinEcran(), 'grand', 'pleinEcran')));
        document.body.append(voilePleinEcran);
    }
    function arreterSurveillance() {
        document.removeEventListener('visibilitychange', surVisibilite);
        document.removeEventListener('fullscreenchange', surPleinEcran);
        document.removeEventListener('webkitfullscreenchange', surPleinEcran);
        if (voilePleinEcran) { voilePleinEcran.remove(); voilePleinEcran = null; }
        if (estPleinEcran() && document.exitFullscreen) document.exitFullscreen().catch(() => {});
    }
    function avantDeQuitter(ev) { if (!termine) { ev.preventDefault(); ev.returnValue = ''; } }
    window.addEventListener('beforeunload', avantDeQuitter);

    async function soumettre(auto) {
        if (termine) return;
        if (!auto) {
            const sansReponse = etat.questions.filter(q => !estRepondue(q)).length;
            const ok = await confirmer(h('div', {},
                h('p', {}, 'Soumettre vos réponses ? Vous ne pourrez plus les modifier.'),
                sansReponse ? h('div', { class: 'encart alerte' }, icone('alerte'), sansReponse + ' question(s) sans réponse.') : h('div', { class: 'encart succes' }, icone('succes'), 'Toutes les questions ont une réponse.')),
            { titre: 'Soumettre l\'examen', icone: 'publier', ok: 'Soumettre', iconeOk: 'publier' });
            if (!ok || termine) return;
        }
        termine = true;
        clearInterval(minuterie);
        Object.values(minuteriesTexte).forEach(clearTimeout);
        const donnees = {};
        for (const [qid, cid] of Object.entries(reponses)) donnees['rep_' + qid] = cid;
        for (const [qid, t] of Object.entries(textes)) donnees['txt_' + qid] = t;
        try {
            afficherFin(await api('POST', '/api/tentatives/' + etat.tentativeId + '/soumettre', donnees));
        } catch (e) {
            if (e.status !== 409) gererErreur(e);
            afficherFin(null);
        }
    }

    function afficherFin(r) {
        window.removeEventListener('beforeunload', avantDeQuitter);
        arreterSurveillance();
        vider(racine);
        document.title = 'Examen terminé · Online Examination System';
        const retour = bouton('Retour à mon espace', () => ouvrirSession({ utilisateur: OSE.utilisateur, csrfToken: OSE.csrf, espace: 'etudiant' }), 'grand', 'chevronDroite');
        let corps;
        if (!r) {
            corps = [h('div', { class: 'pastille' }, icone('succes', 'xl')), h('h1', {}, 'Examen terminé'),
                h('p', { class: 'muet' }, 'Votre tentative a été clôturée. Consultez « Mes résultats » pour connaître votre note.')];
        } else if (r.enAttenteCorrection) {
            corps = [h('div', { class: 'pastille attente' }, icone('sablier', 'xl')), h('h1', {}, 'Copie envoyée'),
                r.soumissionAutomatique ? h('p', { class: 'muet' }, 'Le temps imparti est écoulé : vos réponses ont été soumises automatiquement.') : null,
                h('p', { class: 'muet' }, 'Votre examen contient des questions ouvertes : votre note sera disponible après la correction de votre enseignant.')];
        } else {
            corps = [h('div', { class: 'pastille' }, icone('trophee', 'xl')), h('h1', {}, 'Examen terminé'),
                r.soumissionAutomatique ? h('p', { class: 'muet' }, 'Le temps imparti est écoulé : vos réponses ont été soumises automatiquement.') : null,
                h('div', { class: 'score-final' }, nombre(r.score), h('small', {}, ' / ' + nombre(r.bareme))),
                h('p', { class: 'muet' }, 'Votre note a été calculée automatiquement.')];
        }
        racine.append(h('main', { class: 'passage' }, h('div', { class: 'carte fin-examen' }, corps, retour)));
    }

    etat.questions.forEach((q, i) => {
        const nav = h('button', { type: 'button', class: 'nav-question', 'aria-label': 'Aller à la question ' + (i + 1),
            onclick: () => document.getElementById('question-' + q.id).scrollIntoView({ behavior: 'smooth', block: 'start' }) }, String(i + 1));
        boutonsNav[q.id] = nav;
        navigation.append(nav);
        let corps;
        if (q.type === 'OUVERTE') {
            const etatSauvegarde = h('span', {}, textes[q.id] ? 'Réponse enregistrée' : 'Enregistrement automatique');
            const nbCar = h('span', {});
            const zoneTexte = h('textarea', { maxlength: 10000, placeholder: 'Rédigez votre réponse ici…', 'aria-label': 'Réponse à la question ' + (i + 1) }, textes[q.id] || '');
            const majCar = () => { nbCar.textContent = zoneTexte.value.length + ' / 10 000 caractères'; };
            zoneTexte.addEventListener('input', () => { majCar(); ecrire(q, zoneTexte.value, etatSauvegarde); });
            majCar();
            corps = h('div', { class: 'reponse-libre' }, zoneTexte, h('div', { class: 'etat-sauvegarde' }, etatSauvegarde, nbCar));
        } else {
            const options = q.choix.map((c, j) => {
                const label = h('label', { class: 'option' + (reponses[q.id] === c.id ? ' choisie' : '') });
                const radio = h('input', { type: 'radio', name: 'q' + q.id, checked: reponses[q.id] === c.id, onchange: () => {
                    choisir(q, c);
                    blocs.querySelectorAll('[data-q="' + q.id + '"]').forEach(el => el.classList.remove('choisie'));
                    label.classList.add('choisie');
                } });
                label.setAttribute('data-q', q.id);
                label.append(radio, q.type === 'VRAI_FAUX' ? icone(c.texte === 'Vrai' ? 'succes' : 'echec') : h('span', { class: 'lettre' }, String.fromCharCode(65 + j)),
                    h('span', {}, c.texte));
                return label;
            });
            corps = q.type === 'VRAI_FAUX' ? h('div', { class: 'options-vf' }, options) : h('div', {}, options);
        }
        blocs.append(h('section', { class: 'carte question-bloc', id: 'question-' + q.id },
            h('div', { class: 'entete-question' }, h('span', { class: 'numero' }, 'Question ' + (i + 1) + ' sur ' + total),
                h('div', { class: 'actions' }, badgeType(q.type), badge(nombre(q.points) + ' pt', 'contour'))),
            h('div', { class: 'enonce' }, q.enonce), corps));
    });

    racine.append(h('div', { class: 'passage' },
        h('header', { class: 'passage-entete' },
            h('div', { class: 'titre' }, h('strong', {}, etat.examenTitre), h('span', { class: 'muet' }, 'Réponses enregistrées automatiquement')),
            h('div', { class: 'progression-bloc' }, compteur, h('div', { class: 'progression' }, barre)),
            surveillance ? alertes : null,
            chrono,
            bouton('Soumettre', () => soumettre(false), 'succes', 'publier')),
        h('div', { class: 'passage-corps' },
            h('main', {}, blocs,
                h('div', { class: 'carte centre' }, h('p', { class: 'muet' }, 'Vous avez terminé ? Vérifiez vos réponses puis soumettez votre copie.'),
                    bouton('Soumettre mes réponses', () => soumettre(false), 'succes grand', 'publier'))),
            h('aside', {}, h('div', { class: 'carte' }, h('h3', {}, 'Navigation'), navigation,
                h('div', { class: 'legende-nav' }, h('span', {}, h('i', { class: 'plein' }), 'Répondue'), h('span', {}, h('i'), 'À faire')),
                h('div', { class: 'section-titre' }, 'Information'),
                h('p', { class: 'muet petit-texte' }, etat.messageSurveillance))))));

    if (surveillance) {
        majAlertes();
        document.addEventListener('visibilitychange', surVisibilite);
        document.addEventListener('fullscreenchange', surPleinEcran);
        document.addEventListener('webkitfullscreenchange', surPleinEcran);
        if (!estPleinEcran()) setTimeout(() => { if (!estPleinEcran() && !termine) montrerVoilePleinEcran(); }, 600);
    }
    majProgression();
    tic();
    minuterie = setInterval(tic, 500);
}
