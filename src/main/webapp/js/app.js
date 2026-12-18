'use strict';
/* Point d'entrée : connexion, déconnexion, mise en page (menu latéral) et navigation selon le rôle. */

function marque(sousTitre) {
    return h('div', { class: 'marque' }, h('div', { class: 'logo' }, icone('diplome', 'lg')),
        h('div', {}, h('strong', {}, 'Online Examination'), h('span', {}, sousTitre || 'System')));
}

function afficherConnexion() {
    const racine = document.getElementById('app');
    vider(racine);
    document.title = 'Connexion · Online Examination System';
    const email = h('input', { type: 'email', required: true, autocomplete: 'username', placeholder: 'prenom.nom@ecole.ma' });
    const mdp = h('input', { type: 'password', required: true, autocomplete: 'current-password', placeholder: '••••••••' });
    const voir = bouton(null, () => {
        const visible = mdp.type === 'text';
        mdp.type = visible ? 'password' : 'text';
        voir.replaceChildren(icone(visible ? 'oeil' : 'oeilBarre'));
    }, 'fantome icone petit', 'oeil', 'Afficher ou masquer le mot de passe');
    const erreur = h('div', { 'aria-live': 'assertive' });
    const envoyer = h('button', { type: 'submit', class: 'btn grand bloc' }, 'Se connecter', icone('chevronDroite'));
    const form = h('form', { novalidate: true },
        h('h1', {}, 'Bon retour 👋'),
        h('div', { class: 'sous-titre' }, 'Connectez-vous à votre espace pour continuer.'),
        erreur,
        champ('Adresse email', h('div', { class: 'saisie-icone' }, icone('mail'), email)),
        champ('Mot de passe', h('div', { class: 'saisie-icone' }, icone('cadenas'), mdp, voir)),
        envoyer,
        h('p', { class: 'muet petit-texte' }, 'Un compte vous est attribué par l\'administrateur de la plateforme.'));
    form.addEventListener('submit', async ev => {
        ev.preventDefault();
        vider(erreur);
        if (!email.value.trim() || !mdp.value) {
            erreur.append(h('div', { class: 'message-erreur' }, icone('alerte'), 'Saisissez votre email et votre mot de passe.'));
            return;
        }
        envoyer.disabled = true;
        try {
            ouvrirSession(await api('POST', '/api/auth/login', { email: email.value, motDePasse: mdp.value }));
        } catch (e) {
            erreur.append(h('div', { class: 'message-erreur' }, icone('alerte'), e.message));
            mdp.select();
        } finally { envoyer.disabled = false; }
    });
    racine.append(h('div', { class: 'ecran-connexion' },
        h('div', { class: 'connexion-visuel' },
            marque('Plateforme d\'évaluation'),
            h('div', {},
                h('h2', {}, 'Des examens en ligne simples, fiables et sécurisés.'),
                h('p', {}, 'Préparez vos évaluations, programmez-les, suivez les résultats et analysez la réussite question par question.'),
                h('ul', {},
                    [['qcm', 'QCM, Vrai/Faux et questions ouvertes'], ['calendrier', 'Ouverture et fermeture programmées'],
                        ['bouclier', 'Surveillance annoncée et respectueuse'], ['graphique', 'Statistiques et histogrammes des notes']]
                        .map(([ic, t]) => h('li', {}, h('span', { class: 'pastille' }, icone(ic)), t)))),
            h('div', { class: 'pied' }, 'ENSET Mohammedia · Projet Java Avancé 2026–2027')),
        h('div', { class: 'connexion-formulaire' }, form)));
    email.focus();
}

function ouvrirSession(r) {
    OSE.csrf = r.csrfToken;
    OSE.utilisateur = r.utilisateur;
    montrerEspace(r.espace);
}

async function deconnecter() {
    if (!(await confirmer('Voulez-vous vraiment vous déconnecter ?', { titre: 'Déconnexion', icone: 'sortie', ok: 'Se déconnecter' }))) return;
    try { await api('POST', '/api/auth/logout', {}); } catch (e) { /* session déjà expirée */ }
    OSE.utilisateur = null;
    OSE.csrf = null;
    history.replaceState(null, '', location.pathname);
    afficherConnexion();
    toast('Vous êtes déconnecté.', 'succes');
}

function montrerEspace(espace) {
    const config = OSE.espaces[espace];
    const racine = document.getElementById('app');
    vider(racine);
    if (!config) { afficherConnexion(); return; }
    const u = OSE.utilisateur;

    const nav = h('nav', { 'aria-label': 'Navigation principale' });
    const titre = h('h1', {});
    const sousTitre = h('div', { class: 'sous-titre' });
    const contenu = h('main', { class: 'contenu', id: 'contenu' });
    const coquille = h('div', { class: 'coquille' });
    const fermerMenu = () => coquille.classList.remove('menu-ouvert');
    const aujourdHui = new Date().toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' });

    coquille.append(
        h('aside', { class: 'menu-lateral' },
            marque(config.libelle),
            h('div', { class: 'menu-titre' }, 'Menu'),
            nav,
            h('div', { class: 'menu-bas' },
                h('div', { class: 'profil' }, h('div', { class: 'avatar' }, initiales(u.nom)),
                    h('div', {}, h('div', { class: 'nom' }, u.nom), h('div', { class: 'role' }, u.roleLibelle))),
                bouton('Déconnexion', deconnecter, 'blanc bloc', 'sortie'))),
        h('div', { class: 'voile-menu', onclick: fermerMenu }),
        h('div', { class: 'principal' },
            h('header', { class: 'barre-haut' },
                bouton(null, () => coquille.classList.toggle('menu-ouvert'), 'secondaire icone bouton-menu', 'menu', 'Ouvrir le menu'),
                h('div', { class: 'titres' }, titre, sousTitre),
                h('div', { class: 'droite' }, h('span', { class: 'date-jour' }, icone('calendrier', 'sm'), aujourdHui))),
            contenu));
    racine.append(coquille);

    OSE.ouvrirOnglet = (id, parametre) => {
        const onglet = config.onglets.find(o => o.id === id) || config.onglets[0];
        nav.querySelectorAll('.menu-lien').forEach(b => {
            const actif = b.dataset.id === onglet.id;
            b.classList.toggle('actif', actif);
            if (actif) b.setAttribute('aria-current', 'page'); else b.removeAttribute('aria-current');
        });
        titre.textContent = onglet.titre;
        sousTitre.textContent = onglet.description || '';
        document.title = onglet.titre + ' · Online Examination System';
        if (location.hash !== '#' + onglet.id) history.replaceState(null, '', '#' + onglet.id);
        fermerMenu();
        vider(contenu);
        contenu.style.animation = 'none';
        void contenu.offsetWidth; // relance l'animation d'apparition
        contenu.style.animation = '';
        window.scrollTo({ top: 0 });
        onglet.rendre(contenu, parametre);
    };
    config.onglets.forEach(o => nav.append(h('button', { type: 'button', class: 'menu-lien', 'data-id': o.id,
        onclick: () => OSE.ouvrirOnglet(o.id) }, icone(o.icone), h('span', {}, o.titre))));
    const depuisAdresse = location.hash.slice(1);
    OSE.ouvrirOnglet(config.onglets.some(o => o.id === depuisAdresse) ? depuisAdresse : config.onglets[0].id);
}

(async function demarrer() {
    try {
        ouvrirSession(await api('GET', '/api/auth/me'));
    } catch (e) {
        afficherConnexion();
    }
})();
