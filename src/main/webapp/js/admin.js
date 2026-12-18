'use strict';
/* Espace administrateur : gestion des comptes (BF02). */

OSE.espaces.admin = {
    libelle: 'Administration',
    onglets: [{ id: 'utilisateurs', titre: 'Comptes utilisateurs', icone: 'utilisateurs',
        description: 'Créez, modifiez, activez ou désactivez les comptes de la plateforme.', rendre: rendreUtilisateurs }]
};

const ROLES = { ADMINISTRATEUR: 'Administrateur', ENSEIGNANT: 'Enseignant', ETUDIANT: 'Étudiant' };
const COULEURS_ROLES = { ADMINISTRATEUR: 'violet', ENSEIGNANT: 'bleu', ETUDIANT: '' };

function rendreUtilisateurs(zone) {
    const zoneStats = h('div');
    const zoneListe = h('div');
    const recherche = h('input', { type: 'search', placeholder: 'Rechercher un nom ou un email…' });
    const filtreRole = h('select', {}, h('option', { value: '' }, 'Tous les rôles'),
        ...Object.entries(ROLES).map(([k, v]) => h('option', { value: k }, v)));
    let tous = [];
    zone.append(zoneStats, zoneListe);
    zoneListe.append(squelette());

    async function charger() {
        try {
            tous = await api('GET', '/api/utilisateurs');
            afficherStats();
            afficherListe();
        } catch (e) { gererErreur(e); }
    }

    function afficherStats() {
        vider(zoneStats);
        const n = r => tous.filter(u => u.role === r).length;
        zoneStats.append(h('div', { class: 'stats' },
            carteStat('utilisateurs', 'Comptes', tous.length, 'au total'),
            carteStat('diplome', 'Enseignants', n('ENSEIGNANT'), null, 'violet'),
            carteStat('utilisateur', 'Étudiants', n('ETUDIANT'), null, 'vert'),
            carteStat('cadenas', 'Désactivés', tous.filter(u => !u.actif).length, null, 'orange')));
    }

    function formulaire(u) {
        const creation = !u;
        const nom = h('input', { type: 'text', value: u ? u.nom : '', maxlength: 100, required: true, placeholder: 'Prénom Nom' });
        const email = h('input', { type: 'email', value: u ? u.email : '', maxlength: 150, required: true, placeholder: 'nom@ecole.ma' });
        const role = h('select', {}, Object.entries(ROLES).map(([k, v]) =>
            h('option', { value: k, selected: u ? u.role === k : k === 'ETUDIANT' }, v)));
        const mdp = h('input', { type: 'password', autocomplete: 'new-password', maxlength: 100 });
        const actif = interrupteur('Compte actif', 'L\'utilisateur peut se connecter immédiatement.', true);
        const contenu = h('div', {},
            h('div', { class: 'grille-2' },
                champ('Nom complet', nom, null, true), champ('Adresse email', email, null, true),
                champ('Rôle', role, null, true),
                champ(creation ? 'Mot de passe' : 'Nouveau mot de passe', mdp,
                    creation ? '8 caractères minimum, avec une lettre et un chiffre.' : 'Laisser vide pour le conserver.', creation)),
            creation ? actif.element : null);
        return { contenu, valeurs: () => creation
            ? { nom: nom.value, email: email.value, role: role.value, motDePasse: mdp.value, actif: actif.input.checked }
            : { nom: nom.value, email: email.value, role: role.value, motDePasse: mdp.value } };
    }

    async function ouvrirForm(u) {
        const f = formulaire(u);
        while (true) {
            const ok = await modale({ titre: u ? 'Modifier le compte' : 'Nouveau compte', sousTitre: u ? u.email : 'Créer un accès à la plateforme',
                icone: u ? 'modifier' : 'utilisateur', taille: 'moyenne', contenu: f.contenu,
                actions: [{ texte: 'Annuler', style: 'secondaire', valeur: false }, { texte: 'Enregistrer', icone: 'valider', valeur: true }] });
            if (!ok) return;
            try {
                if (u) await api('POST', '/api/utilisateurs/' + u.id + '/modifier', f.valeurs());
                else await api('POST', '/api/utilisateurs', f.valeurs());
                toast(u ? 'Compte modifié.' : 'Compte créé.', 'succes');
                charger();
                return;
            } catch (e) { gererErreur(e); } // la fenêtre se rouvre avec les valeurs saisies
        }
    }

    function afficherListe() {
        vider(zoneListe);
        const moi = OSE.utilisateur.id;
        const mot = recherche.value.trim().toLowerCase();
        const lignes = tous.filter(u => (!filtreRole.value || u.role === filtreRole.value) &&
            (!mot || u.nom.toLowerCase().includes(mot) || u.email.toLowerCase().includes(mot)));
        zoneListe.append(carte('Comptes (' + lignes.length + ')', 'Les changements de rôle ou d\'état prennent effet immédiatement.',
            [bouton('Nouveau compte', () => ouvrirForm(null), '', 'plus')],
            h('div', { class: 'filtres' }, h('div', { class: 'saisie-icone' }, icone('recherche'), recherche), filtreRole),
            tableau([
                { titre: 'Utilisateur', rendu: u => h('div', { class: 'cellule-personne' }, h('div', { class: 'avatar' }, initiales(u.nom)),
                    h('div', {}, h('div', { class: 'principal-cellule' }, u.nom), h('div', { class: 'secondaire-cellule' }, u.email))) },
                { titre: 'Rôle', rendu: u => badge(ROLES[u.role] || u.role, COULEURS_ROLES[u.role]) },
                { titre: 'État', rendu: u => u.actif ? badgeStatutSimple('Actif', 'vert') : badgeStatutSimple('Désactivé', 'rouge') },
                { titre: '', classe: 'num', rendu: u => h('div', { class: 'actions fin' },
                    bouton('Modifier', () => ouvrirForm(u), 'secondaire petit', 'modifier'),
                    u.id === moi ? null : bouton(u.actif ? 'Désactiver' : 'Activer', () => basculer(u), 'secondaire petit', u.actif ? 'cadenas' : 'valider'),
                    u.id === moi ? null : bouton(null, () => supprimer(u), 'danger-doux petit icone', 'supprimer', 'Supprimer')) }
            ], lignes, 'Aucun compte ne correspond à la recherche.', 'utilisateurs')));
    }

    function badgeStatutSimple(t, c) { return h('span', { class: 'badge ' + c }, h('span', { class: 'point' }), t); }

    recherche.addEventListener('input', afficherListe);
    filtreRole.addEventListener('change', afficherListe);

    async function basculer(u) {
        if (u.actif && !(await confirmer('Désactiver le compte de ' + u.nom + ' ? Il ne pourra plus se connecter.',
            { titre: 'Désactiver le compte', ok: 'Désactiver', danger: true }))) return;
        try {
            await api('POST', '/api/utilisateurs/' + u.id + '/actif', { actif: !u.actif });
            toast(u.actif ? 'Compte désactivé.' : 'Compte activé.', 'succes');
            charger();
        } catch (e) { gererErreur(e); }
    }

    async function supprimer(u) {
        let impact;
        try { impact = await api('GET', '/api/utilisateurs/' + u.id + '/impact-suppression'); } catch (e) { gererErreur(e); return; }
        const pertes = [];
        if (impact.nbExamens > 0) pertes.push(pluriel(impact.nbExamens, 'examen') + ' créé' + (impact.nbExamens > 1 ? 's' : '') + ' par ce compte');
        if (impact.nbTentativesSurExamens > 0) pertes.push(pluriel(impact.nbTentativesSurExamens, 'tentative') + ' d\'étudiants sur ces examens');
        if (impact.nbTentativesPassees > 0) pertes.push(pluriel(impact.nbTentativesPassees, 'tentative') + ' passée' + (impact.nbTentativesPassees > 1 ? 's' : '') + ' par ce compte');
        if (pertes.length) pertes.push('les réponses, notes, corrections et événements de surveillance associés');
        const ok = await confirmerSuppression({
            titre: 'Supprimer le compte', sousTitre: u.nom + ' · ' + (ROLES[u.role] || u.role),
            message: 'Voulez-vous vraiment supprimer définitivement le compte de ' + u.nom + ' (' + u.email + ') ?'
                + (pertes.length ? ' Pour seulement bloquer l\'accès en gardant l\'historique, utilisez plutôt « Désactiver ».' : ''),
            pertes
        });
        if (!ok) return;
        try {
            await api('POST', '/api/utilisateurs/' + u.id + '/supprimer', { cascade: true });
            toast(pertes.length ? 'Compte et données associées supprimés.' : 'Compte supprimé.', 'succes');
            charger();
        } catch (e) { gererErreur(e); }
    }

    charger();
}
