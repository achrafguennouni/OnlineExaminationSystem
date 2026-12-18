'use strict';
/* Espace enseignant : tableau de bord, examens (BF03, BF06, programmation, surveillance), banque de questions
   (BF04, BF05 : QCM, Vrai/Faux, questions ouvertes), importation (BF14), résultats et statistiques (BF13),
   correction manuelle des questions ouvertes. */

OSE.espaces.enseignant = {
    libelle: 'Espace enseignant',
    onglets: [
        { id: 'accueil', titre: 'Tableau de bord', icone: 'tableau', description: 'Vue d\'ensemble de vos examens et de vos copies.', rendre: rendreAccueilEnseignant },
        { id: 'examens', titre: 'Mes examens', icone: 'examen', description: 'Créez, programmez, publiez et clôturez vos examens.', rendre: rendreExamens },
        { id: 'questions', titre: 'Banque de questions', icone: 'banque', description: 'QCM, Vrai/Faux et questions ouvertes réutilisables.', rendre: rendreQuestions },
        { id: 'import', titre: 'Importation CSV', icone: 'importer', description: 'Ajoutez des questions en lot après vérification.', rendre: rendreImport },
        { id: 'resultats', titre: 'Résultats', icone: 'graphique', description: 'Notes, statistiques, histogramme et correction des copies.', rendre: rendreResultats }
    ]
};

/* ------------------------------------------------------------------ Tableau de bord */

function rendreAccueilEnseignant(zone) {
    zone.append(squelette(3));
    (async () => {
        try {
            const [examens, resultats, questions] = await Promise.all([
                api('GET', '/api/examens'), api('GET', '/api/resultats'), api('GET', '/api/questions')]);
            vider(zone);
            const publies = examens.filter(e => e.statut === 'PUBLIE').length;
            const brouillons = examens.filter(e => e.statut === 'BROUILLON').length;
            const aCorriger = resultats.filter(r => r.statut === 'EN_CORRECTION');
            const corrigees = resultats.filter(r => r.statut === 'CORRIGEE' && r.score !== null);
            const moyenne20 = corrigees.length
                ? corrigees.reduce((a, r) => a + (r.bareme ? 20 * r.score / r.bareme : 0), 0) / corrigees.length : null;
            zone.append(h('div', { class: 'stats' },
                carteStat('examen', 'Examens', examens.length, publies + ' publié(s) · ' + brouillons + ' brouillon(s)'),
                carteStat('banque', 'Questions dans la banque', questions.length,
                    questions.filter(q => q.type === 'OUVERTE').length + ' ouverte(s) · ' + questions.filter(q => q.type === 'VRAI_FAUX').length + ' Vrai/Faux', 'violet'),
                carteStat('copie', 'Copies à corriger', aCorriger.length, aCorriger.length ? 'Questions ouvertes en attente' : 'Tout est à jour', aCorriger.length ? 'orange' : 'vert'),
                carteStat('trophee', 'Moyenne générale', moyenne20 === null ? '—' : nombre(moyenne20), corrigees.length + ' copie(s) corrigée(s)', 'vert', moyenne20 === null ? null : '/ 20')));

            const maintenant = new Date();
            const programmes = examens.filter(e => e.statut !== 'TERMINE' && (e.dateOuverture || e.dateFermeture))
                .sort((a, b) => (versDate(a.dateOuverture || a.dateFermeture) - versDate(b.dateOuverture || b.dateFermeture)));
            const listeProgrammes = programmes.length ? h('ul', { class: 'liste-simple' }, programmes.slice(0, 6).map(e => {
                const d = versDate(e.dateOuverture || e.dateFermeture);
                return h('li', {},
                    h('div', { class: 'date-bloc' }, h('strong', {}, String(d.getDate())), h('span', {}, d.toLocaleString('fr-FR', { month: 'short' }))),
                    h('div', { class: 'corps' }, h('strong', {}, e.titre),
                        h('span', { class: 'muet petit-texte' }, periodeTexte(e))),
                    e.statut === 'BROUILLON' ? badgeStatut('BROUILLON') : badgeStatut(e.etatAcces));
            })) : etatVide('calendrier', 'Aucun examen programmé', 'Ajoutez des dates d\'ouverture et de fermeture à vos examens.');

            const recents = resultats.slice(0, 6);
            zone.append(h('div', { class: 'grille-2' },
                carte('Examens programmés', 'Prochaines ouvertures et fermetures', [bouton('Mes examens', () => OSE.ouvrirOnglet('examens'), 'secondaire petit', 'chevronDroite')], listeProgrammes),
                carte('Dernières copies', 'Les plus récentes de vos examens', [bouton('Tous les résultats', () => OSE.ouvrirOnglet('resultats'), 'secondaire petit', 'chevronDroite')],
                    recents.length ? h('ul', { class: 'liste-simple' }, recents.map(r => h('li', {},
                        h('div', { class: 'avatar' }, initiales(r.etudiantNom)),
                        h('div', { class: 'corps' }, h('strong', {}, r.etudiantNom), h('span', { class: 'muet petit-texte' }, r.examenTitre + ' · ' + dateFr(r.debut))),
                        r.statut === 'CORRIGEE' ? h('span', { class: 'gras num' }, nombre(r.score) + ' / ' + nombre(r.bareme)) : badgeStatut(r.statut))))
                        : etatVide('copie', 'Aucune copie pour l\'instant'))));
            if (aCorriger.length) {
                zone.prepend(h('div', { class: 'encart alerte' }, icone('copie'),
                    h('div', {}, h('strong', {}, aCorriger.length + ' copie(s) attendent votre correction. '),
                        'Les questions ouvertes doivent être notées manuellement pour publier la note définitive.'),
                    bouton('Corriger', () => OSE.ouvrirOnglet('resultats', aCorriger[0].examenId), 'petit', 'chevronDroite')));
            }
            if (maintenant && !examens.length) {
                zone.append(carte(null, null, null, etatVide('etincelle', 'Bienvenue !', 'Commencez par ajouter des questions à la banque, puis créez votre premier examen.',
                    h('div', { class: 'actions' }, bouton('Ajouter une question', () => OSE.ouvrirOnglet('questions'), 'secondaire', 'plus'),
                        bouton('Créer un examen', () => OSE.ouvrirOnglet('examens'), '', 'plus')))));
            }
        } catch (e) { vider(zone); gererErreur(e); }
    })();
}

function periodeTexte(e) {
    if (e.dateOuverture && e.dateFermeture) return 'Du ' + dateFr(e.dateOuverture) + ' au ' + dateFr(e.dateFermeture);
    if (e.dateOuverture) return 'À partir du ' + dateFr(e.dateOuverture);
    if (e.dateFermeture) return 'Jusqu\'au ' + dateFr(e.dateFermeture);
    return 'Sans limite de date';
}

/* ------------------------------------------------------------------ Examens */

function champsProgrammation(examen) {
    const ouverture = h('input', { type: 'datetime-local', value: versSaisieDate(examen && examen.dateOuverture) });
    const fermeture = h('input', { type: 'datetime-local', value: versSaisieDate(examen && examen.dateFermeture) });
    const surveillance = interrupteur('Activer la surveillance de l\'examen',
        'Plein écran exigé ; les changements d\'onglet et les sorties du plein écran sont enregistrés et visibles dans les résultats. '
        + 'Les étudiants en sont informés avant de commencer.', examen && examen.surveillanceActive);
    const element = h('div', {},
        h('div', { class: 'grille-2' },
            champ('Ouverture (date et heure)', ouverture, 'Laisser vide : accessible dès la publication.'),
            champ('Fermeture (date et heure)', fermeture, 'Laisser vide : pas de date limite. Les copies en cours sont soumises à la fermeture.')),
        surveillance.element);
    return {
        element,
        valeurs: () => ({ dateOuverture: ouverture.value, dateFermeture: fermeture.value, surveillanceActive: surveillance.input.checked }),
        verifier: () => {
            if (ouverture.value && fermeture.value && fermeture.value <= ouverture.value) {
                toast('La fermeture doit être postérieure à l\'ouverture.', 'erreur');
                return false;
            }
            return true;
        }
    };
}

function rendreExamens(zone) {
    const zoneForm = h('div');
    const zoneListe = h('div');
    zone.append(zoneForm, zoneListe);
    zoneListe.append(squelette());

    async function charger() {
        try { afficherListe(await api('GET', '/api/examens')); } catch (e) { gererErreur(e); }
    }

    async function ouvrirForm(examen) {
        try {
            const questions = await api('GET', '/api/questions');
            const detail = examen ? await api('GET', '/api/examens/' + examen.id) : null;
            afficherForm(detail, questions);
            zoneForm.scrollIntoView({ behavior: 'smooth', block: 'start' });
        } catch (e) { gererErreur(e); }
    }

    function afficherForm(examen, questions) {
        vider(zoneForm);
        const selection = new Set(examen ? examen.questionIds : []);
        const titre = h('input', { type: 'text', value: examen ? examen.titre : '', maxlength: 150, placeholder: 'Ex. Java avancé — Contrôle 2' });
        const duree = h('input', { type: 'number', min: 1, max: 1440, value: examen ? examen.dureeMinutes : 30 });
        const bareme = h('input', { type: 'number', min: 0, step: '0.25', value: examen ? examen.bareme : 20 });
        const prog = champsProgrammation(examen);
        const total = h('div', { class: 'total-points' });
        const filtre = h('input', { type: 'search', placeholder: 'Filtrer par énoncé ou catégorie…' });
        let filtreType = '';
        const typeSeg = segments([{ valeur: '', libelle: 'Tous' }, { valeur: 'QCM', libelle: 'QCM', icone: 'qcm' },
            { valeur: 'VRAI_FAUX', libelle: 'Vrai/Faux', icone: 'vraiFaux' }, { valeur: 'OUVERTE', libelle: 'Ouvertes', icone: 'texte' }],
        '', v => { filtreType = v; afficherQuestions(); });
        const zoneQuestions = h('div', { class: 'liste-questions' });

        function totalPoints() { return questions.filter(q => selection.has(q.id)).reduce((s2, q) => s2 + q.points, 0); }
        function majTotal() {
            const t = totalPoints();
            const coherent = Math.abs(t - Number(bareme.value)) < 0.01;
            total.className = 'total-points ' + (coherent && selection.size ? 'ok' : 'ko');
            vider(total);
            total.append(icone(coherent && selection.size ? 'succes' : 'info'),
                selection.size + ' question(s) sélectionnée(s) — total : ' + nombre(t) + ' pt' +
                (coherent ? ' (égal au barème)' : ' · doit être égal au barème (' + nombre(bareme.value) + ') pour publier'));
        }
        function afficherQuestions() {
            vider(zoneQuestions);
            const mot = filtre.value.trim().toLowerCase();
            const visibles = questions.filter(q => (!filtreType || q.type === filtreType) && (!mot || q.enonce.toLowerCase().includes(mot) ||
                (q.categorie || '').toLowerCase().includes(mot)));
            if (!visibles.length) zoneQuestions.append(etatVide('banque', 'Aucune question', 'Ajoutez des questions dans la banque de questions.'));
            visibles.forEach(q => {
                const ligne = h('label', { class: 'ligne-question' + (selection.has(q.id) ? ' selectionnee' : '') });
                const cb = h('input', { type: 'checkbox', checked: selection.has(q.id), onchange: () => {
                    if (cb.checked) selection.add(q.id); else selection.delete(q.id);
                    ligne.classList.toggle('selectionnee', cb.checked);
                    majTotal();
                } });
                ligne.append(cb, h('div', { class: 'texte' }, h('div', {}, q.enonce),
                    h('div', { class: 'meta' }, badgeType(q.type), badge(nombre(q.points) + ' pt', 'contour'), q.categorie ? badge(q.categorie) : null)));
                zoneQuestions.append(ligne);
            });
        }
        filtre.addEventListener('input', afficherQuestions);
        bareme.addEventListener('input', majTotal);

        async function enregistrer() {
            if (!titre.value.trim()) { toast('Le titre est obligatoire.', 'erreur'); titre.focus(); return; }
            if (!prog.verifier()) return;
            const donnees = Object.assign({ titre: titre.value, dureeMinutes: duree.value, bareme: bareme.value,
                questionIds: Array.from(selection) }, prog.valeurs());
            try {
                if (examen) await api('POST', '/api/examens/' + examen.id + '/modifier', donnees);
                else await api('POST', '/api/examens', donnees);
                toast(examen ? 'Examen mis à jour (brouillon).' : 'Examen créé en brouillon. Publiez-le quand il est prêt.', 'succes');
                vider(zoneForm);
                charger();
            } catch (e) { gererErreur(e); }
        }

        afficherQuestions();
        majTotal();
        zoneForm.append(h('section', { class: 'carte accent' },
            h('div', { class: 'carte-entete' }, h('div', {}, h('h2', {}, icone(examen ? 'modifier' : 'plus'), examen ? 'Modifier l\'examen' : 'Nouvel examen'),
                h('div', { class: 'description' }, 'L\'examen est enregistré en brouillon : vous pourrez le publier ensuite.')),
            bouton(null, () => vider(zoneForm), 'fantome icone', 'fermer', 'Fermer')),
            h('div', { class: 'section-titre' }, 'Informations générales'),
            h('div', { class: 'grille-3' }, champ('Titre', titre, null, true), champ('Durée (minutes)', duree, null, true),
                champ('Barème (total des points)', bareme, null, true)),
            h('div', { class: 'section-titre' }, 'Programmation et surveillance'),
            prog.element,
            h('div', { class: 'section-titre' }, 'Questions de l\'examen'),
            h('div', { class: 'filtres' }, h('div', { class: 'saisie-icone' }, icone('recherche'), filtre), typeSeg.element),
            zoneQuestions, total,
            h('div', { class: 'barre-actions' },
                bouton('Annuler', () => vider(zoneForm), 'secondaire'),
                bouton('Barème = total des points', () => { bareme.value = totalPoints(); majTotal(); }, 'secondaire', 'rafraichir'),
                boutonAsync('Enregistrer le brouillon', enregistrer, '', 'valider'))));
        titre.focus();
    }

    async function programmer(e) {
        const prog = champsProgrammation(e);
        const ok = await modale({ titre: 'Programmer l\'examen', sousTitre: e.titre, icone: 'calendrier', taille: 'moyenne',
            contenu: h('div', {}, e.statut === 'PUBLIE' ? h('div', { class: 'encart' }, icone('info'),
                'L\'examen est publié : les nouvelles dates s\'appliquent immédiatement aux étudiants.') : null, prog.element),
            actions: [{ texte: 'Annuler', style: 'secondaire', valeur: false }, { texte: 'Enregistrer', icone: 'valider', valeur: true, verifier: prog.verifier }] });
        if (!ok) return;
        try {
            await api('POST', '/api/examens/' + e.id + '/planifier', prog.valeurs());
            toast('Programmation enregistrée.', 'succes');
            charger();
        } catch (err) { gererErreur(err); }
    }

    function afficherListe(examens) {
        vider(zoneListe);
        const compte = st => examens.filter(e => e.statut === st).length;
        zoneListe.append(
            h('div', { class: 'stats' },
                carteStat('examen', 'Brouillons', compte('BROUILLON'), 'à compléter puis publier', 'orange'),
                carteStat('publier', 'Publiés', compte('PUBLIE'), examens.filter(e => e.statut === 'PUBLIE' && e.etatAcces === 'OUVERT').length + ' ouvert(s) actuellement', 'vert'),
                carteStat('cadenas', 'Terminés', compte('TERMINE'), 'résultats consultables'),
                carteStat('bouclier', 'Surveillés', examens.filter(e => e.surveillanceActive).length, 'onglets et plein écran', 'violet')),
            carte('Mes examens (' + examens.length + ')', 'Un examen publié n\'est plus modifiable, mais sa programmation peut être ajustée.',
                [bouton('Nouvel examen', () => ouvrirForm(null), '', 'plus')],
                tableau([
                    { titre: 'Examen', rendu: e => h('div', {}, h('div', { class: 'principal-cellule' }, e.titre),
                        h('div', { class: 'secondaire-cellule' }, e.dureeMinutes + ' min · ' + e.nbQuestions + ' question(s) · ' + nombre(e.totalPoints) + ' / ' + nombre(e.bareme) + ' pts')) },
                    { titre: 'Période', rendu: e => h('div', { class: 'secondaire-cellule' }, periodeTexte(e)) },
                    { titre: 'Statut', rendu: e => h('div', { class: 'actions' }, badgeStatut(e.statut),
                        e.statut === 'PUBLIE' && e.etatAcces !== 'OUVERT' ? badgeStatut(e.etatAcces) : null,
                        e.surveillanceActive ? badge('Surveillé', 'violet', 'bouclier') : null) },
                    { titre: '', rendu: e => h('div', { class: 'actions fin' },
                        e.statut === 'BROUILLON' ? bouton('Modifier', () => ouvrirForm(e), 'secondaire petit', 'modifier') : null,
                        e.statut === 'BROUILLON' ? bouton('Publier', () => publier(e), 'petit', 'publier') : null,
                        e.statut !== 'TERMINE' ? bouton(null, () => programmer(e), 'secondaire petit icone', 'calendrier', 'Programmer (dates, surveillance)') : null,
                        e.statut === 'PUBLIE' ? bouton('Clôturer', () => cloturer(e), 'secondaire petit', 'cadenas') : null,
                        e.statut !== 'BROUILLON' ? bouton('Résultats', () => OSE.ouvrirOnglet('resultats', e.id), 'secondaire petit', 'graphique') : null,
                        bouton(null, () => supprimer(e), 'danger-doux petit icone', 'supprimer', 'Supprimer')) }
                ], examens, 'Aucun examen. Créez-en un avec « Nouvel examen ».', 'examen')));
    }

    async function action(e, nom, message) {
        try {
            await api('POST', '/api/examens/' + e.id + '/' + nom, {});
            toast(message, 'succes');
            charger();
        } catch (err) { gererErreur(err); }
    }

    async function publier(e) {
        const contenu = h('div', {}, h('p', {}, 'Une fois publié, l\'examen « ' + e.titre + ' » devient visible par les étudiants et ne peut plus être modifié.'),
            h('ul', { class: 'liste-infos' },
                h('li', {}, icone('horloge'), e.dureeMinutes + ' minutes'),
                h('li', {}, icone('calendrier'), periodeTexte(e)),
                h('li', {}, icone('bouclier'), e.surveillanceActive ? 'Surveillance activée (annoncée aux étudiants)' : 'Sans surveillance')));
        if (await confirmer(contenu, { titre: 'Publier l\'examen', icone: 'publier', ok: 'Publier', iconeOk: 'publier' })) {
            await action(e, 'publier', 'Examen publié.');
        }
    }

    async function cloturer(e) {
        if (await confirmer('Clôturer « ' + e.titre + ' » ? Les étudiants ne pourront plus le commencer.',
            { titre: 'Clôturer l\'examen', icone: 'cadenas', ok: 'Clôturer', ton: 'alerte' })) {
            await action(e, 'cloturer', 'Examen clôturé.');
        }
    }

    async function supprimer(e) {
        let impact;
        try { impact = await api('GET', '/api/examens/' + e.id + '/impact-suppression'); } catch (err) { gererErreur(err); return; }
        const ok = await confirmerSuppression({
            titre: 'Supprimer l\'examen', sousTitre: e.titre,
            message: 'Voulez-vous vraiment supprimer l\'examen « ' + e.titre + ' » ? Les questions restent dans la banque.',
            pertes: impact.nbTentatives > 0 ? [
                pluriel(impact.nbTentatives, 'tentative') + ' de ' + pluriel(impact.nbEtudiants, 'étudiant'),
                'leurs réponses, notes, corrections et événements de surveillance'] : []
        });
        if (!ok) return;
        try {
            await api('POST', '/api/examens/' + e.id + '/supprimer', { cascade: true });
            toast(impact.nbTentatives > 0 ? 'Examen et ' + pluriel(impact.nbTentatives, 'tentative') + ' supprimés.' : 'Examen supprimé.', 'succes');
            charger();
        } catch (err) { gererErreur(err); }
    }

    charger();
}

/* ------------------------------------------------------------------ Banque de questions */

function rendreQuestions(zone) {
    const zoneForm = h('div');
    const zoneListe = h('div');
    zone.append(zoneForm, zoneListe);
    zoneListe.append(squelette());
    const filtreCategorie = h('select', {});
    const filtreType = h('select', {}, h('option', { value: '' }, 'Tous les types'),
        h('option', { value: 'QCM' }, 'QCM'), h('option', { value: 'VRAI_FAUX' }, 'Vrai / Faux'), h('option', { value: 'OUVERTE' }, 'Question ouverte'));
    const filtreTexte = h('input', { type: 'search', placeholder: 'Rechercher dans les énoncés…' });
    let minuterie = null;

    async function chargerCategories() {
        try {
            const cats = await api('GET', '/api/questions/categories');
            const actuelle = filtreCategorie.value;
            vider(filtreCategorie);
            filtreCategorie.append(h('option', { value: '' }, 'Toutes les catégories'),
                ...cats.map(c => h('option', { value: c, selected: c === actuelle }, c)));
            return cats;
        } catch (e) { gererErreur(e); return []; }
    }

    async function charger() {
        try {
            const p = new URLSearchParams();
            if (filtreCategorie.value) p.set('categorie', filtreCategorie.value);
            if (filtreType.value) p.set('type', filtreType.value);
            if (filtreTexte.value.trim()) p.set('q', filtreTexte.value.trim());
            afficherListe(await api('GET', '/api/questions?' + p.toString()));
        } catch (e) { gererErreur(e); }
    }
    filtreCategorie.addEventListener('change', charger);
    filtreType.addEventListener('change', charger);
    filtreTexte.addEventListener('input', () => { clearTimeout(minuterie); minuterie = setTimeout(charger, 250); });

    function afficherForm(q, categories) {
        vider(zoneForm);
        const enonce = h('textarea', { maxlength: 5000, placeholder: 'Saisissez l\'énoncé de la question…' }, q ? q.enonce : '');
        const points = h('input', { type: 'number', min: 0, step: '0.25', value: q ? q.points : 1 });
        const categorie = h('input', { type: 'text', list: 'liste-categories', maxlength: 100, value: q && q.categorie ? q.categorie : '', placeholder: 'Ex. Java, SQL…' });
        const datalist = h('datalist', { id: 'liste-categories' }, categories.map(c => h('option', { value: c })));

        // --- QCM
        const zoneChoix = h('div');
        const lignes = [];
        const nomRadio = 'bonne-' + Date.now();
        function majLettres() {
            lignes.forEach((l, i) => { l.lettre.textContent = String.fromCharCode(65 + i); l.ligne.classList.toggle('correct', l.radio.checked); });
        }
        function ajouterLigne(texte, correct) {
            const radio = h('input', { type: 'radio', name: nomRadio, checked: !!correct, 'aria-label': 'Bonne réponse', onchange: majLettres });
            const saisie = h('input', { type: 'text', value: texte || '', maxlength: 1000, placeholder: 'Texte du choix' });
            const lettre = h('span', { class: 'lettre' });
            const ligne = h('div', { class: 'choix-ligne' }, radio, lettre, saisie,
                bouton(null, () => {
                    if (lignes.length <= 2) { toast('Un QCM doit garder au moins deux choix.', 'erreur'); return; }
                    lignes.splice(lignes.indexOf(entree), 1); ligne.remove(); majLettres();
                }, 'fantome petit icone', 'fermer', 'Retirer ce choix'));
            const entree = { texte: saisie, radio, lettre, ligne };
            lignes.push(entree);
            zoneChoix.append(ligne);
            majLettres();
        }
        if (q && q.type === 'QCM') q.choix.forEach(c => ajouterLigne(c.texte, c.estCorrect));
        else for (let i = 0; i < 4; i++) ajouterLigne('', i === 0);
        const blocQcm = h('div', {}, h('div', { class: 'libelle-champ' }, 'Choix de réponse (cochez la bonne réponse)'), zoneChoix,
            bouton('Ajouter un choix', () => { if (lignes.length < 10) ajouterLigne('', false); else toast('Dix choix au maximum.', 'erreur'); }, 'secondaire petit', 'plus'));

        // --- Vrai / Faux
        let bonneVF = q && q.type === 'VRAI_FAUX' ? (q.choix.find(c => c.estCorrect) || {}).texte === 'Vrai' ? 'vrai' : 'faux' : 'vrai';
        const optVrai = h('label', { class: 'vf-option vrai' }, h('input', { type: 'radio', name: nomRadio + '-vf' }), icone('succes'), 'Vrai');
        const optFaux = h('label', { class: 'vf-option faux' }, h('input', { type: 'radio', name: nomRadio + '-vf' }), icone('echec'), 'Faux');
        function majVF() { optVrai.classList.toggle('actif', bonneVF === 'vrai'); optFaux.classList.toggle('actif', bonneVF === 'faux'); }
        optVrai.addEventListener('click', () => { bonneVF = 'vrai'; majVF(); });
        optFaux.addEventListener('click', () => { bonneVF = 'faux'; majVF(); });
        majVF();
        const blocVF = h('div', {}, h('div', { class: 'libelle-champ' }, 'Bonne réponse'), h('div', { class: 'vf-choix' }, optVrai, optFaux),
            h('div', { class: 'aide' }, 'Correction automatique : les points sont attribués si l\'étudiant choisit la bonne réponse.'));

        // --- Question ouverte
        const attendue = h('textarea', { maxlength: 5000, placeholder: 'Éléments de réponse attendus, barème indicatif… (visible par vous seul)' },
            q && q.reponseAttendue ? q.reponseAttendue : '');
        const blocOuverte = h('div', {}, h('div', { class: 'encart' }, icone('texte'),
            'L\'étudiant répond en texte libre. La copie est corrigée manuellement depuis l\'onglet Résultats ; la note définitive est publiée après votre correction.'),
        champ('Réponse attendue (facultatif)', attendue, 'Ces éléments vous sont rappelés pendant la correction ; ils ne sont jamais montrés aux étudiants.'));

        const zoneType = h('div');
        const typeSeg = segments([
            { valeur: 'QCM', libelle: 'QCM', icone: 'qcm' }, { valeur: 'VRAI_FAUX', libelle: 'Vrai / Faux', icone: 'vraiFaux' },
            { valeur: 'OUVERTE', libelle: 'Question ouverte', icone: 'texte' }], q ? q.type : 'QCM', afficherType);
        function afficherType(t) { vider(zoneType); zoneType.append(t === 'OUVERTE' ? blocOuverte : t === 'VRAI_FAUX' ? blocVF : blocQcm); }
        afficherType(typeSeg.valeur());

        async function enregistrer() {
            const type = typeSeg.valeur();
            const donnees = { type, enonce: enonce.value, points: points.value, categorie: categorie.value };
            if (type === 'QCM') {
                donnees.choix = lignes.map(l => l.texte.value);
                donnees.correct = lignes.findIndex(l => l.radio.checked) + 1;
                if (!donnees.correct) { toast('Cochez la bonne réponse.', 'erreur'); return; }
            } else if (type === 'VRAI_FAUX') {
                donnees.bonneReponse = bonneVF;
            } else {
                donnees.reponseAttendue = attendue.value;
            }
            try {
                if (q) await api('POST', '/api/questions/' + q.id + '/modifier', donnees);
                else await api('POST', '/api/questions', donnees);
                toast(q ? 'Question modifiée.' : 'Question ajoutée à la banque.', 'succes');
                vider(zoneForm);
                await chargerCategories();
                charger();
            } catch (e) { gererErreur(e); }
        }

        zoneForm.append(h('section', { class: 'carte accent' },
            h('div', { class: 'carte-entete' }, h('div', {}, h('h2', {}, icone(q ? 'modifier' : 'plus'), q ? 'Modifier la question' : 'Nouvelle question'),
                h('div', { class: 'description' }, 'Choisissez le type de question puis complétez les champs.')),
            bouton(null, () => vider(zoneForm), 'fantome icone', 'fermer', 'Fermer')),
            h('div', { class: 'champ' }, h('div', { class: 'libelle-champ' }, 'Type de question'), typeSeg.element),
            champ('Énoncé', enonce, null, true),
            h('div', { class: 'grille-2' }, champ('Points', points, null, true), champ('Catégorie', categorie, 'Facultative : sert à filtrer la banque.'), datalist),
            zoneType,
            h('div', { class: 'barre-actions' }, bouton('Annuler', () => vider(zoneForm), 'secondaire'), boutonAsync('Enregistrer', enregistrer, '', 'valider'))));
        zoneForm.scrollIntoView({ behavior: 'smooth', block: 'start' });
        enonce.focus();
    }

    async function ouvrirForm(q) {
        try {
            const categories = await api('GET', '/api/questions/categories');
            afficherForm(q ? await api('GET', '/api/questions/' + q.id) : null, categories);
        } catch (e) { gererErreur(e); }
    }

    function rendreReponse(q) {
        if (q.type === 'OUVERTE') {
            return q.reponseAttendue ? h('div', { class: 'secondaire-cellule' }, 'Attendu : ' + q.reponseAttendue) : h('div', { class: 'secondaire-cellule' }, 'Correction manuelle');
        }
        return h('ul', { class: 'choix-liste' }, q.choix.map(c => h('li', { class: c.estCorrect ? 'bonne' : '' },
            c.estCorrect ? icone('succes', 'sm') : h('span', { class: 'ico sm' }), c.texte)));
    }

    function afficherListe(questions) {
        vider(zoneListe);
        zoneListe.append(carte('Banque de questions (' + questions.length + ')', 'Les questions utilisées dans un examen publié ne sont plus modifiables.',
            [bouton('Nouvelle question', () => ouvrirForm(null), '', 'plus')],
            h('div', { class: 'filtres' }, h('div', { class: 'saisie-icone' }, icone('recherche'), filtreTexte), filtreType, filtreCategorie),
            tableau([
                { titre: 'Question', rendu: q => h('div', {}, h('div', { class: 'enonce-tableau' }, q.enonce), rendreReponse(q)) },
                { titre: 'Type', rendu: q => badgeType(q.type) },
                { titre: 'Points', classe: 'num', rendu: q => nombre(q.points) },
                { titre: 'Catégorie', rendu: q => q.categorie ? badge(q.categorie) : h('span', { class: 'muet' }, '—') },
                { titre: '', rendu: q => h('div', { class: 'actions fin' },
                    bouton('Modifier', () => ouvrirForm(q), 'secondaire petit', 'modifier'),
                    bouton(null, () => supprimer(q), 'danger-doux petit icone', 'supprimer', 'Supprimer')) }
            ], questions, 'Aucune question ne correspond aux filtres.', 'banque')));
    }

    async function supprimer(q) {
        if (!(await confirmer('Supprimer définitivement cette question de la banque ?', { titre: 'Supprimer la question', ok: 'Supprimer', danger: true, iconeOk: 'supprimer' }))) return;
        try {
            await api('POST', '/api/questions/' + q.id + '/supprimer', {});
            toast('Question supprimée.', 'succes');
            await chargerCategories();
            charger();
        } catch (e) { gererErreur(e); }
    }

    chargerCategories().then(charger);
}

/* ------------------------------------------------------------------ Importation CSV (BF14) */

function rendreImport(zone) {
    const fichier = h('input', { type: 'file', accept: '.csv,text/csv' });
    const nomFichier = h('span', { class: 'muet petit-texte' }, 'Glissez un fichier ici ou cliquez pour parcourir (.csv, 1 Mo max.)');
    const depot = h('label', { class: 'zone-import' }, fichier, h('div', { class: 'pastille' }, icone('importer', 'lg')),
        h('strong', {}, 'Choisir un fichier CSV'), nomFichier);
    const zoneApercu = h('div');
    fichier.addEventListener('change', () => { nomFichier.textContent = fichier.files.length ? fichier.files[0].name : ''; });
    ['dragenter', 'dragover'].forEach(t => depot.addEventListener(t, ev => { ev.preventDefault(); depot.classList.add('survol'); }));
    ['dragleave', 'drop'].forEach(t => depot.addEventListener(t, () => depot.classList.remove('survol')));
    depot.addEventListener('drop', ev => {
        ev.preventDefault();
        if (ev.dataTransfer.files.length) { fichier.files = ev.dataTransfer.files; nomFichier.textContent = fichier.files[0].name; }
    });

    async function analyser() {
        if (!fichier.files.length) { toast('Sélectionnez un fichier CSV.', 'erreur'); return; }
        const donnees = new FormData();
        donnees.append('fichier', fichier.files[0]);
        try {
            afficherApercu(await api('POST', '/api/questions/import/apercu', donnees));
        } catch (e) { vider(zoneApercu); gererErreur(e); }
    }

    async function confirmerImport() {
        try {
            const r = await api('POST', '/api/questions/import/confirmer', {});
            toast(r.importees + ' question(s) ajoutée(s) à la banque.', 'succes');
            vider(zoneApercu);
            fichier.value = '';
            nomFichier.textContent = 'Glissez un fichier ici ou cliquez pour parcourir (.csv, 1 Mo max.)';
        } catch (e) { gererErreur(e); }
    }

    function afficherApercu(r) {
        vider(zoneApercu);
        zoneApercu.append(
            h('div', { class: 'stats' },
                carteStat('liste', 'Lignes lues', r.totalLignes),
                carteStat('succes', 'Questions valides', r.nbValides, 'prêtes à être ajoutées', 'vert'),
                carteStat('alerte', 'Lignes en erreur', r.nbErreurs, r.nbErreurs ? 'ne seront pas importées' : 'aucune', r.nbErreurs ? 'rouge' : '')),
            r.nbErreurs ? carte('Lignes à corriger', 'Ces lignes sont ignorées ; corrigez le fichier puis relancez l\'analyse si besoin.', null,
                tableau([{ titre: 'Ligne', classe: 'num', rendu: e => e.ligne }, { titre: 'Problème', rendu: e => h('span', { class: 'badge rouge' }, e.message) }], r.erreurs)) : null,
            r.nbValides ? carte('Aperçu des questions valides', 'Rien n\'est enregistré tant que vous n\'avez pas confirmé.',
                [boutonAsync('Importer ' + r.nbValides + ' question(s)', confirmerImport, 'succes', 'valider')],
                tableau([
                    { titre: 'Énoncé', rendu: q => h('div', { class: 'enonce-tableau' }, q.enonce) },
                    { titre: 'Type', rendu: q => badgeType(q.type) },
                    { titre: 'Points', classe: 'num', rendu: q => nombre(q.points) },
                    { titre: 'Bonne réponse', rendu: q => q.type === 'OUVERTE' ? h('span', { class: 'muet' }, 'Correction manuelle') : (q.choix.find(c => c.estCorrect) || {}).texte }
                ], r.valides)) : null);
        zoneApercu.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }

    zone.append(
        h('div', { class: 'grille-graphiques' },
            carte('Importer des questions', 'Étape 1 : analyse et vérification du fichier, sans aucune écriture en base.', null,
                depot, h('div', { class: 'barre-actions' }, boutonAsync('Analyser le fichier', analyser, '', 'recherche'))),
            carte('Format attendu', 'UTF-8, séparateur « ; » ou « , », en-tête obligatoire.', null,
                h('ul', { class: 'liste-infos' },
                    h('li', {}, icone('qcm'), 'QCM : choix1 … choix6 et bonne_reponse (numéro du bon choix).'),
                    h('li', {}, icone('vraiFaux'), 'Vrai/Faux : colonne type = VRAI_FAUX, bonne_reponse = vrai ou faux.'),
                    h('li', {}, icone('texte'), 'Ouverte : type = OUVERTE, reponse_attendue facultative.')),
                h('div', { class: 'actions' },
                    h('a', { class: 'btn secondaire petit', href: 'api/questions/import/modele' }, icone('telecharger'), 'Modèle QCM'),
                    h('a', { class: 'btn secondaire petit', href: 'api/questions/import/modele?format=complet' }, icone('telecharger'), 'Modèle complet (3 types)')))),
        zoneApercu);
}

/* ------------------------------------------------------------------ Résultats et statistiques */

function rendreResultats(zone, examenIdInitial) {
    const choix = h('select', { 'aria-label': 'Choisir un examen' });
    const zoneRes = h('div');
    zone.append(carte('Résultats par examen', 'Sélectionnez un examen publié ou terminé pour afficher ses statistiques.', null, champ('Examen', choix)), zoneRes);

    async function afficher(id) {
        vider(zoneRes);
        if (!id) {
            zoneRes.append(carte(null, null, null, etatVide('graphique', 'Aucun examen sélectionné', 'Choisissez un examen dans la liste ci-dessus.')));
            return;
        }
        zoneRes.append(squelette(5));
        try {
            const r = await api('GET', '/api/resultats/examen/' + id);
            vider(zoneRes);
            const s2 = r.statistiques;
            const b = r.examen.bareme;
            zoneRes.append(h('div', { class: 'stats' },
                carteStat('utilisateurs', 'Copies', s2.nbTentatives, s2.nbCorrigees + ' corrigée(s)' + (s2.nbEnCours ? ' · ' + s2.nbEnCours + ' en cours' : '')),
                carteStat('trophee', 'Moyenne', nombre(s2.moyenne), 'médiane ' + nombre(s2.mediane) + ' · écart-type ' + nombre(s2.ecartType), 'vert', s2.moyenne === null ? null : '/ ' + nombre(b)),
                carteStat('pourcentage', 'Taux de réussite', pourcent(s2.tauxReussite), s2.nbAdmis + ' copie(s) ≥ ' + nombre(b / 2), 'violet'),
                carteStat('graphique', 'Note min / max', s2.min === null ? '—' : nombre(s2.min) + ' – ' + nombre(s2.max), 'sur ' + nombre(b)),
                carteStat('copie', 'À corriger', s2.nbACorriger, 'questions ouvertes', s2.nbACorriger ? 'orange' : ''),
                carteStat('bouclier', 'Alertes de surveillance', s2.nbAlertes, r.examen.surveillanceActive ? 'onglets / plein écran' : 'surveillance désactivée', s2.nbAlertes ? 'rouge' : '')));

            const difficiles = r.questionsDifficiles;
            zoneRes.append(h('div', { class: 'grille-graphiques' },
                carte('Histogramme des notes', 'Répartition des copies corrigées par intervalle de notes.', null, histogrammeNotes(r.distribution, b)),
                carte('Réussite par question', 'Pourcentage de copies obtenant au moins la moitié des points de la question.', null,
                    difficiles.length ? h('div', { class: 'encart danger' }, icone('alerte'),
                        h('div', {}, h('strong', {}, difficiles.length + ' question(s) difficile(s) : '),
                            difficiles.map((q, i) => (i ? ', ' : '') + '« ' + abreger(q.enonce, 50) + ' » (' + pourcent(q.tauxReussite) + ')').join(''))) : null,
                    barresReussite(r.statistiquesQuestions, r.seuilDifficile))));

            zoneRes.append(carte('Copies (' + r.resultats.length + ')', 'Ouvrez une copie pour la consulter ou corriger ses questions ouvertes.', null,
                tableau([
                    { titre: 'Étudiant', rendu: l => h('div', { class: 'cellule-personne' }, h('div', { class: 'avatar' }, initiales(l.etudiantNom)),
                        h('div', {}, h('div', { class: 'principal-cellule' }, l.etudiantNom), h('div', { class: 'secondaire-cellule' }, l.etudiantEmail))) },
                    { titre: 'Passé le', rendu: l => dateFr(l.debut) },
                    { titre: 'Statut', rendu: l => badgeStatut(l.statut) },
                    { titre: 'Alertes', rendu: l => l.nbAlertes ? badge(l.nbAlertes + ' alerte(s)', 'rouge', 'alerte') : h('span', { class: 'muet' }, '—') },
                    { titre: 'Note', classe: 'num', rendu: l => l.score === null ? h('span', { class: 'muet' }, '—')
                        : h('div', {}, h('span', { class: 'gras' }, nombre(l.score) + ' / ' + nombre(l.bareme)),
                            l.statut === 'EN_CORRECTION' ? h('div', { class: 'secondaire-cellule' }, 'provisoire') : null) },
                    { titre: '', rendu: l => l.statut === 'EN_COURS' ? null : h('div', { class: 'actions fin' },
                        l.statut === 'EN_CORRECTION' ? bouton('Corriger', () => ouvrirCopie(l.tentativeId, () => afficher(id)), 'petit', 'modifier')
                            : bouton('Voir la copie', () => ouvrirCopie(l.tentativeId, () => afficher(id)), 'secondaire petit', 'oeil')) }
                ], r.resultats, 'Aucune copie pour cet examen.', 'copie')));
        } catch (e) { vider(zoneRes); gererErreur(e); }
    }

    (async () => {
        try {
            const examens = (await api('GET', '/api/examens')).filter(e => e.statut !== 'BROUILLON');
            const initial = examenIdInitial !== undefined && examenIdInitial !== null ? String(examenIdInitial) : '';
            // Correctif : les options sont ajoutées une par une (append(...)) — un tableau passé à append()
            // était converti en texte et la liste déroulante restait vide.
            choix.append(h('option', { value: '' }, examens.length ? '— Choisir un examen —' : 'Aucun examen publié'),
                ...examens.map(e => h('option', { value: String(e.id) }, e.titre + ' · ' + STATUTS[e.statut][0])));
            if (initial && examens.some(e => String(e.id) === initial)) choix.value = initial;
            else if (!initial && examens.length) choix.value = String(examens[0].id);
            choix.addEventListener('change', () => afficher(choix.value));
            afficher(choix.value);
        } catch (e) { gererErreur(e); }
    })();
}

function abreger(t, n) { return t.length > n ? t.slice(0, n - 1) + '…' : t; }

/** Copie détaillée : réponses, correction manuelle des questions ouvertes, événements de surveillance. */
async function ouvrirCopie(tentativeId, apresCorrection) {
    let c;
    try { c = await api('GET', '/api/resultats/tentative/' + tentativeId); } catch (e) { gererErreur(e); return; }
    const t = c.tentative;
    const notes = [];
    const items = c.items.map((it, i) => {
        const q = it.question;
        const bloc = h('div', { class: 'copie-item' + (it.aNoter ? ' a-noter' : '') },
            h('div', { class: 'entete-question' }, h('div', { class: 'actions' }, h('span', { class: 'gras' }, 'Question ' + (i + 1)), badgeType(q.type)),
                q.type === 'OUVERTE'
                    ? (it.aNoter ? badge('À noter', 'orange', 'modifier') : badge(nombre(it.pointsObtenus) + ' / ' + nombre(q.points) + ' pt', 'bleu'))
                    : badge(nombre(it.pointsObtenus) + ' / ' + nombre(q.points) + ' pt', it.correcte ? 'vert' : 'rouge', it.correcte ? 'succes' : 'echec')),
            h('div', { class: 'enonce' }, q.enonce));
        if (q.type === 'OUVERTE') {
            bloc.append(h('div', { class: 'reponse' }, it.reponseTexte && it.reponseTexte.trim() ? it.reponseTexte : h('em', { class: 'muet' }, 'Aucune réponse écrite (0 point).')));
            if (q.reponseAttendue) bloc.append(h('div', { class: 'attendue' }, h('strong', {}, 'Réponse attendue : '), q.reponseAttendue));
            if (it.reponseTexte && it.reponseTexte.trim()) {
                const pts = h('input', { type: 'number', min: 0, max: q.points, step: '0.25', value: it.aNoter ? '' : it.pointsObtenus, placeholder: '0 – ' + nombre(q.points) });
                const com = h('textarea', { maxlength: 2000, placeholder: 'Commentaire pour l\'étudiant (facultatif)' }, it.commentaire || '');
                notes.push({ q, pts, com });
                bloc.append(h('div', { class: 'notation' }, champ('Points (sur ' + nombre(q.points) + ')', pts), champ('Commentaire', com)));
            }
        } else {
            bloc.append(h('div', { class: 'reponse' }, it.choixTexte ? 'Réponse : ' + it.choixTexte : h('em', { class: 'muet' }, 'Sans réponse')),
                h('ul', { class: 'choix-liste' }, q.choix.map(ch => h('li', { class: ch.estCorrect ? 'bonne' : '' },
                    ch.estCorrect ? icone('succes', 'sm') : h('span', { class: 'ico sm' }), ch.texte))));
        }
        return bloc;
    });
    const evenements = c.evenements || [];
    const contenu = h('div', {},
        h('div', { class: 'stats' },
            carteStat('trophee', t.statut === 'EN_CORRECTION' ? 'Note provisoire' : 'Note', nombre(t.score), null, 'vert', '/ ' + nombre(t.bareme)),
            carteStat('copie', 'Questions à noter', c.nbANoter, null, c.nbANoter ? 'orange' : ''),
            carteStat('bouclier', 'Alertes', evenements.length, null, evenements.length ? 'rouge' : '')),
        evenements.length ? h('div', {}, h('div', { class: 'section-titre' }, 'Surveillance (données visibles par vous seul)'),
            h('ul', { class: 'chronologie' }, evenements.map(ev => h('li', {}, icone(ev.type === 'SORTIE_PLEIN_ECRAN' ? 'pleinEcran' : 'onglet'), ev.libelle, h('time', {}, dateFr(ev.date)))))) : null,
        h('div', { class: 'section-titre' }, 'Réponses'), items);
    const actions = [{ texte: 'Fermer', style: 'secondaire', valeur: false }];
    if (notes.length) actions.push({ texte: 'Enregistrer la correction', icone: 'valider', valeur: true });
    const r = await modale({ titre: 'Copie de ' + t.etudiantNom, sousTitre: t.examenTitre + ' · ' + dateFr(t.debut), icone: 'copie', taille: 'large', contenu, actions });
    if (!r) return;
    const donnees = {};
    for (const n of notes) {
        const v = n.pts.value.trim();
        if (v !== '' && (Number(v) < 0 || Number(v) > n.q.points)) {
            toast('Les points doivent être compris entre 0 et ' + nombre(n.q.points) + '.', 'erreur');
            return ouvrirCopie(tentativeId, apresCorrection);
        }
        donnees['pts_' + n.q.id] = v;
        donnees['com_' + n.q.id] = n.com.value;
    }
    try {
        const res = await api('POST', '/api/resultats/tentative/' + tentativeId + '/noter', donnees);
        toast(res.statut === 'CORRIGEE' ? 'Copie corrigée : note définitive ' + nombre(res.score) + ' / ' + nombre(res.bareme) + '.'
            : 'Correction enregistrée. Des questions restent à noter.', 'succes');
        if (apresCorrection) apresCorrection();
    } catch (e) { gererErreur(e); }
}
