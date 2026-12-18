'use strict';
/* Aides d'interface. Tout le texte est inséré via des nœuds texte (aucun innerHTML) : protection XSS.
   Aucun attribut « style » n'est utilisé (politique CSP « style-src 'self' »). */

const SVG_NS = 'http://www.w3.org/2000/svg';

function h(tag, props, ...enfants) {
    const el = document.createElement(tag);
    for (const [cle, valeur] of Object.entries(props || {})) {
        if (valeur === null || valeur === undefined || valeur === false) continue;
        if (cle === 'class') el.className = valeur;
        else if (cle.startsWith('on') && typeof valeur === 'function') el.addEventListener(cle.slice(2).toLowerCase(), valeur);
        else if (cle === 'value' || cle === 'checked' || cle === 'disabled' || cle === 'selected') el[cle] = valeur;
        else el.setAttribute(cle, valeur === true ? '' : valeur);
    }
    for (const enfant of enfants.flat(Infinity)) {
        if (enfant === null || enfant === undefined || enfant === false) continue;
        el.append(enfant);
    }
    return el;
}

/** Élément SVG (graphiques et icônes). */
function s(tag, attrs, ...enfants) {
    const el = document.createElementNS(SVG_NS, tag);
    for (const [cle, valeur] of Object.entries(attrs || {})) {
        if (valeur === null || valeur === undefined || valeur === false) continue;
        if (cle.startsWith('on') && typeof valeur === 'function') el.addEventListener(cle.slice(2).toLowerCase(), valeur);
        else el.setAttribute(cle, valeur);
    }
    for (const enfant of enfants.flat(Infinity)) {
        if (enfant === null || enfant === undefined || enfant === false) continue;
        el.append(enfant);
    }
    return el;
}

function vider(el) { while (el.firstChild) el.removeChild(el.firstChild); }

/* ------------------------------------------------------------------ Icônes (jeu cohérent, trait 2px) */
const ICONES = {
    tableau: [['rect', 3, 3, 7, 9, 1.5], ['rect', 14, 3, 7, 5, 1.5], ['rect', 14, 12, 7, 9, 1.5], ['rect', 3, 16, 7, 5, 1.5]],
    examen: [['path', 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z'], ['path', 'M14 3v5h5'], ['path', 'M9 13h6'], ['path', 'M9 17h4']],
    banque: [['ellipse', 12, 5, 8, 3], ['path', 'M4 5v14c0 1.7 3.6 3 8 3s8-1.3 8-3V5'], ['path', 'M4 12c0 1.7 3.6 3 8 3s8-1.3 8-3']],
    importer: [['path', 'M12 15V3'], ['path', 'M7 8l5-5 5 5'], ['path', 'M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4']],
    telecharger: [['path', 'M12 3v12'], ['path', 'M7 10l5 5 5-5'], ['path', 'M4 15v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4']],
    graphique: [['path', 'M3 3v18h18'], ['path', 'M7 16v-5'], ['path', 'M12 16V7'], ['path', 'M17 16v-8']],
    utilisateurs: [['circle', 9, 8, 4], ['path', 'M2 21v-1a6 6 0 0 1 6-6h2a6 6 0 0 1 6 6v1'], ['path', 'M16 3.5a4 4 0 0 1 0 7.5'], ['path', 'M22 21v-1a6 6 0 0 0-4-5.6']],
    utilisateur: [['circle', 12, 8, 4], ['path', 'M4 21v-1a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v1']],
    sortie: [['path', 'M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4'], ['path', 'M16 17l5-5-5-5'], ['path', 'M21 12H9']],
    plus: [['path', 'M12 5v14'], ['path', 'M5 12h14']],
    modifier: [['path', 'M12 20h9'], ['path', 'M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z']],
    supprimer: [['path', 'M3 6h18'], ['path', 'M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2'], ['path', 'M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6'], ['path', 'M10 11v6'], ['path', 'M14 11v6']],
    publier: [['path', 'M22 2 11 13'], ['path', 'M22 2 15 22l-4-9-9-4z']],
    cadenas: [['rect', 4, 11, 16, 10, 2], ['path', 'M8 11V7a4 4 0 0 1 8 0v4']],
    calendrier: [['rect', 3, 4, 18, 18, 2], ['path', 'M16 2v4'], ['path', 'M8 2v4'], ['path', 'M3 10h18']],
    horloge: [['circle', 12, 12, 10], ['path', 'M12 6v6l4 2']],
    oeil: [['path', 'M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z'], ['circle', 12, 12, 3]],
    oeilBarre: [['path', 'M3 3l18 18'], ['path', 'M10.6 5.1A10 10 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3.2 4.2'], ['path', 'M6.6 6.6A17 17 0 0 0 2 12s3.5 7 10 7a9.7 9.7 0 0 0 5.4-1.6'], ['path', 'M9.9 9.9a3 3 0 0 0 4.2 4.2']],
    valider: [['path', 'M20 6 9 17l-5-5']],
    fermer: [['path', 'M18 6 6 18'], ['path', 'M6 6l12 12']],
    alerte: [['path', 'M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z'], ['path', 'M12 9v4'], ['path', 'M12 17h.01']],
    bouclier: [['path', 'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z'], ['path', 'M9 12l2 2 4-4']],
    lecture: [['path', 'M7 4l13 8-13 8z']],
    menu: [['path', 'M3 6h18'], ['path', 'M3 12h18'], ['path', 'M3 18h18']],
    recherche: [['circle', 11, 11, 7], ['path', 'M21 21l-4.3-4.3']],
    trophee: [['circle', 12, 8, 6], ['path', 'M8.2 13.2 7 22l5-3 5 3-1.2-8.8']],
    succes: [['circle', 12, 12, 10], ['path', 'M8 12l3 3 5-6']],
    echec: [['circle', 12, 12, 10], ['path', 'M15 9l-6 6'], ['path', 'M9 9l6 6']],
    aide: [['circle', 12, 12, 10], ['path', 'M9.1 9a3 3 0 0 1 5.8 1c0 2-3 3-3 3'], ['path', 'M12 17h.01']],
    info: [['circle', 12, 12, 10], ['path', 'M12 16v-4'], ['path', 'M12 8h.01']],
    liste: [['path', 'M8 6h13'], ['path', 'M8 12h13'], ['path', 'M8 18h13'], ['path', 'M3 6h.01'], ['path', 'M3 12h.01'], ['path', 'M3 18h.01']],
    pleinEcran: [['path', 'M8 3H5a2 2 0 0 0-2 2v3'], ['path', 'M21 8V5a2 2 0 0 0-2-2h-3'], ['path', 'M3 16v3a2 2 0 0 0 2 2h3'], ['path', 'M16 21h3a2 2 0 0 0 2-2v-3']],
    chevronDroite: [['path', 'M9 18l6-6-6-6']],
    rafraichir: [['path', 'M21 12a9 9 0 1 1-3-6.7L21 8'], ['path', 'M21 3v5h-5']],
    livre: [['path', 'M2 4h6a4 4 0 0 1 4 4v13a3 3 0 0 0-3-3H2z'], ['path', 'M22 4h-6a4 4 0 0 0-4 4v13a3 3 0 0 1 3-3h7z']],
    diplome: [['path', 'M22 10 12 5 2 10l10 5 10-5z'], ['path', 'M6 12v5c3 2 9 2 12 0v-5'], ['path', 'M22 10v6']],
    texte: [['path', 'M4 6h16'], ['path', 'M4 12h16'], ['path', 'M4 18h10']],
    vraiFaux: [['circle', 7.5, 12, 4.5], ['path', 'M5.5 12l1.5 1.5 2.5-3'], ['path', 'M14 9.5l5 5'], ['path', 'M19 9.5l-5 5']],
    qcm: [['rect', 3, 4, 5, 5, 1], ['path', 'M11 6.5h10'], ['rect', 3, 15, 5, 5, 1], ['path', 'M11 17.5h10'], ['path', 'M4.2 6.5l1.2 1.2 1.8-2.2']],
    cible: [['circle', 12, 12, 10], ['circle', 12, 12, 6], ['circle', 12, 12, 2]],
    pourcentage: [['path', 'M19 5 5 19'], ['circle', 6.5, 6.5, 2.5], ['circle', 17.5, 17.5, 2.5]],
    copie: [['path', 'M9 11l2 2 4-4'], ['path', 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z']],
    mail: [['rect', 2, 4, 20, 16, 2], ['path', 'M22 6l-10 7L2 6']],
    onglet: [['rect', 2, 4, 20, 16, 2], ['path', 'M2 9h20'], ['path', 'M9 4v5']],
    sablier: [['path', 'M6 2h12'], ['path', 'M6 22h12'], ['path', 'M7 2v4l5 6 5-6V2'], ['path', 'M7 22v-4l5-6 5 6v4']],
    etincelle: [['path', 'M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z'], ['path', 'M19 17l.8 2.2L22 20l-2.2.8L19 23l-.8-2.2L16 20l2.2-.8z']]
};

function icone(nom, classe) {
    const def = ICONES[nom] || ICONES.info;
    const svg = s('svg', { class: 'ico' + (classe ? ' ' + classe : ''), viewBox: '0 0 24 24', 'aria-hidden': 'true', focusable: 'false' });
    for (const [type, ...a] of def) {
        if (type === 'path') svg.append(s('path', { d: a[0] }));
        else if (type === 'circle') svg.append(s('circle', { cx: a[0], cy: a[1], r: a[2] }));
        else if (type === 'ellipse') svg.append(s('ellipse', { cx: a[0], cy: a[1], rx: a[2], ry: a[3] }));
        else if (type === 'rect') svg.append(s('rect', { x: a[0], y: a[1], width: a[2], height: a[3], rx: a[4] || 0 }));
    }
    return svg;
}

/* ------------------------------------------------------------------ Notifications */
function toast(message, type) {
    const nomIcone = type === 'succes' ? 'succes' : type === 'erreur' ? 'alerte' : 'info';
    const t = h('div', { class: 'toast ' + (type || 'info'), role: type === 'erreur' ? 'alert' : 'status' },
        icone(nomIcone), h('div', { class: 'corps' }, message));
    const fermer = () => { t.classList.add('sortie'); setTimeout(() => t.remove(), 250); };
    t.append(h('button', { type: 'button', class: 'fermer', 'aria-label': 'Fermer', onclick: fermer }, icone('fermer', 'sm')));
    document.getElementById('toasts').append(t);
    setTimeout(fermer, type === 'erreur' ? 6500 : 3800);
}

function gererErreur(e) {
    if (e.status === 401 && OSE.utilisateur) {
        OSE.utilisateur = null;
        OSE.csrf = null;
        fermerModales();
        afficherConnexion();
    }
    toast(e.message, 'erreur');
}

/* ------------------------------------------------------------------ Formats */
function nombre(n) {
    if (n === null || n === undefined || n === '') return '—';
    return Number(n).toLocaleString('fr-FR', { maximumFractionDigits: 2 });
}

function pourcent(n) { return n === null || n === undefined ? '—' : nombre(n) + ' %'; }

/** « 2026-12-20 09:30:00 » (format JSON du serveur) -> objet Date local. */
function versDate(texte) {
    if (!texte) return null;
    const d = new Date(String(texte).replace(' ', 'T'));
    return isNaN(d.getTime()) ? null : d;
}

function dateFr(texte, avecHeure = true) {
    const d = versDate(texte);
    if (!d) return '—';
    const options = { day: '2-digit', month: 'short', year: 'numeric' };
    if (avecHeure) Object.assign(options, { hour: '2-digit', minute: '2-digit' });
    return d.toLocaleString('fr-FR', options);
}

/** Valeur pour un champ <input type="datetime-local"> (AAAA-MM-JJTHH:MM). */
function versSaisieDate(texte) {
    if (!texte) return '';
    return String(texte).replace(' ', 'T').slice(0, 16);
}

function initiales(nom) {
    return String(nom || '?').split(/\s+/).filter(m => m && /\p{L}/u.test(m[0])).slice(0, 2).map(m => m[0].toUpperCase()).join('') || '?';
}

/* ------------------------------------------------------------------ Composants */
function badge(texte, couleur, nomIcone) {
    return h('span', { class: 'badge ' + (couleur || '') }, nomIcone ? icone(nomIcone) : null, texte);
}

const STATUTS = {
    BROUILLON: ['Brouillon', 'orange'], PUBLIE: ['Publié', 'vert'], TERMINE: ['Terminé', ''],
    EN_COURS: ['En cours', 'bleu'], SOUMISE: ['Soumise', 'orange'], EN_CORRECTION: ['À corriger', 'violet'], CORRIGEE: ['Corrigée', 'vert'],
    A_VENIR: ['À venir', 'bleu'], OUVERT: ['Ouvert', 'vert'], FERME: ['Fermé', '']
};
function badgeStatut(statut) {
    const [libelle, couleur] = STATUTS[statut] || [statut, ''];
    return h('span', { class: 'badge ' + couleur }, h('span', { class: 'point' }), libelle);
}

const TYPES_QUESTION = {
    QCM: ['QCM', 'bleu', 'qcm'], VRAI_FAUX: ['Vrai / Faux', 'violet', 'vraiFaux'], OUVERTE: ['Ouverte', 'orange', 'texte']
};
function badgeType(type) {
    const [libelle, couleur, ic] = TYPES_QUESTION[type] || TYPES_QUESTION.QCM;
    return badge(libelle, couleur, ic);
}

/** Construit un tableau : colonnes = [{titre, rendu: ligne => noeud|texte, classe}]. */
function tableau(colonnes, lignes, messageVide, iconeVide) {
    if (!lignes.length) return etatVide(iconeVide || 'liste', messageVide || 'Aucune donnée.');
    return h('div', { class: 'defilement' }, h('table', {},
        h('thead', {}, h('tr', {}, colonnes.map(c => h('th', { class: c.classe || null }, c.titre)))),
        h('tbody', {}, lignes.map(l => h('tr', {}, colonnes.map(c => h('td', { class: c.classe || null }, c.rendu(l))))))));
}

function etatVide(nomIcone, titre, texte, action) {
    return h('div', { class: 'vide' }, h('div', { class: 'pastille' }, icone(nomIcone, 'lg')),
        h('strong', {}, titre), texte ? h('div', { class: 'petit-texte' }, texte) : null, action || null);
}

function squelette(lignes = 4) {
    return h('div', { class: 'carte', 'aria-busy': 'true' },
        h('div', { class: 'squelette l40' }), Array.from({ length: lignes }, (_, i) => h('div', { class: 'squelette ' + (i % 2 ? 'l60' : 'l80') })));
}

function champ(libelle, controle, aide, requis) {
    if (controle && !controle.id && /^(INPUT|SELECT|TEXTAREA)$/.test(controle.tagName)) controle.id = 'c' + Math.random().toString(36).slice(2, 9);
    return h('div', { class: 'champ' },
        h('label', { for: controle && controle.id ? controle.id : null }, libelle, requis ? h('span', { class: 'requis' }, '*') : null),
        controle, aide ? h('div', { class: 'aide' }, aide) : null);
}

function bouton(texte, onclick, style, nomIcone, titre) {
    return h('button', { type: 'button', class: 'btn ' + (style || ''), onclick, title: titre || null, 'aria-label': (!texte && titre) ? titre : null },
        nomIcone ? icone(nomIcone) : null, texte || null);
}

/** Bouton qui se désactive pendant l'action asynchrone (évite les doubles envois). */
function boutonAsync(texte, action, style, nomIcone) {
    const b = bouton(texte, async () => {
        if (b.disabled) return;
        b.disabled = true;
        try { await action(); } finally { b.disabled = false; }
    }, style, nomIcone);
    return b;
}

function carte(titre, description, actions, ...contenu) {
    return h('section', { class: 'carte' },
        (titre || actions) ? h('div', { class: 'carte-entete' },
            h('div', {}, titre ? h('h2', {}, titre) : null, description ? h('div', { class: 'description' }, description) : null),
            actions ? h('div', { class: 'actions' }, actions) : null) : null,
        contenu);
}

function carteStat(nomIcone, libelle, valeur, detail, ton, suffixe) {
    return h('div', { class: 'stat ' + (ton || '') }, h('div', { class: 'pastille' }, icone(nomIcone, 'lg')),
        h('div', {}, h('div', { class: 'libelle' }, libelle),
            h('div', { class: 'valeur' }, valeur, suffixe ? h('small', {}, suffixe) : null),
            detail ? h('div', { class: 'detail' }, detail) : null));
}

function interrupteur(libelle, aide, coche) {
    const input = h('input', { type: 'checkbox', checked: !!coche });
    const label = h('label', { class: 'interrupteur' }, input, h('span', { class: 'rail' }),
        h('span', {}, h('strong', {}, libelle), aide ? h('span', { class: 'aide' }, aide) : null));
    return { element: label, input };
}

function segments(options, valeurInitiale, surChangement) {
    const conteneur = h('div', { class: 'segments', role: 'tablist' });
    let valeur = valeurInitiale;
    const boutons = options.map(o => {
        const b = h('button', { type: 'button', class: 'onglet-seg' + (o.valeur === valeur ? ' actif' : ''), role: 'tab',
            'aria-selected': String(o.valeur === valeur), onclick: () => choisir(o.valeur) }, o.icone ? icone(o.icone) : null, o.libelle);
        b.dataset.valeur = o.valeur;
        return b;
    });
    function choisir(v) {
        valeur = v;
        boutons.forEach(b => { const a = b.dataset.valeur === v; b.classList.toggle('actif', a); b.setAttribute('aria-selected', String(a)); });
        if (surChangement) surChangement(v);
    }
    conteneur.append(...boutons);
    return { element: conteneur, valeur: () => valeur, choisir };
}

/* ------------------------------------------------------------------ Fenêtres modales */
const pileModales = [];

function fermerModales() { while (pileModales.length) pileModales.pop().fermer(null); }

/**
 * Ouvre une fenêtre modale. actions = [{texte, style, icone, valeur, avant(), verifier()}].
 * Retourne une promesse résolue avec la « valeur » de l'action choisie (null si fermée).
 * « avant » est exécutée de façon synchrone dans le clic (utile pour le plein écran).
 */
function modale({ titre, sousTitre, icone: nomIcone, ton, contenu, actions, taille }) {
    return new Promise(resolve => {
        const precedent = document.activeElement;
        const voile = h('div', { class: 'voile' });
        const fenetre = h('div', { class: 'modale ' + (taille || ''), role: 'dialog', 'aria-modal': 'true' });
        const idTitre = 'm' + Math.random().toString(36).slice(2, 8);
        fenetre.setAttribute('aria-labelledby', idTitre);
        let fini = false;
        const entree = {
            fermer: valeur => {
                if (fini) return;
                fini = true;
                document.removeEventListener('keydown', clavier);
                voile.remove();
                const i = pileModales.indexOf(entree);
                if (i >= 0) pileModales.splice(i, 1);
                if (precedent && precedent.focus) precedent.focus();
                resolve(valeur);
            }
        };
        function clavier(ev) { if (ev.key === 'Escape' && pileModales[pileModales.length - 1] === entree) entree.fermer(null); }
        const pied = (actions || []).length ? h('div', { class: 'modale-pied' }, actions.map(a => {
            const b = bouton(a.texte, () => {
                if (a.verifier && !a.verifier()) return;
                if (a.avant) a.avant();
                entree.fermer(a.valeur === undefined ? true : a.valeur);
            }, a.style || '', a.icone);
            if (a.desactive) b.disabled = true;
            a.element = b;
            return b;
        })) : null;
        fenetre.append(
            h('div', { class: 'modale-entete' },
                nomIcone ? h('div', { class: 'pastille ' + (ton || '') }, icone(nomIcone, 'lg')) : null,
                h('div', {}, h('h2', { id: idTitre }, titre), sousTitre ? h('div', { class: 'muet petit-texte' }, sousTitre) : null),
                bouton(null, () => entree.fermer(null), 'fantome icone fermer', 'fermer', 'Fermer')),
            h('div', { class: 'modale-corps' }, contenu),
            pied);
        voile.append(fenetre);
        voile.addEventListener('mousedown', ev => { if (ev.target === voile) entree.fermer(null); });
        document.addEventListener('keydown', clavier);
        pileModales.push(entree);
        document.body.append(voile);
        const cible = fenetre.querySelector('input, textarea, select') || (pied && pied.lastChild);
        if (cible) cible.focus();
        entree.fenetre = fenetre;
    });
}

/** Confirmation stylée (remplace window.confirm). Retourne une promesse de booléen. */
async function confirmer(message, options) {
    const o = options || {};
    const r = await modale({
        titre: o.titre || 'Confirmation', icone: o.icone || (o.danger ? 'alerte' : 'aide'), ton: o.danger ? 'danger' : (o.ton || ''),
        contenu: typeof message === 'string' ? h('p', {}, message) : message,
        actions: [{ texte: o.annuler || 'Annuler', style: 'secondaire', valeur: false },
            { texte: o.ok || 'Confirmer', style: o.danger ? 'danger' : '', icone: o.iconeOk || null, valeur: true, avant: o.avant }]
    });
    return r === true;
}

/**
 * Confirmation de suppression définitive avec cascade (V3).
 * pertes : lignes décrivant les données supprimées avec l'élément (ex. « 12 tentatives »).
 * S'il y a des pertes, une case doit être cochée avant que le bouton « Supprimer » soit actif.
 */
async function confirmerSuppression({ titre, sousTitre, message, pertes }) {
    const liste = (pertes || []).filter(Boolean);
    const caseOk = h('input', { type: 'checkbox' });
    const boutonOk = { texte: 'Supprimer définitivement', style: 'danger', icone: 'supprimer', valeur: true, desactive: liste.length > 0 };
    const contenu = h('div', {}, h('p', {}, message),
        liste.length ? h('div', {},
            h('div', { class: 'encart danger' }, icone('alerte'), h('div', {},
                h('strong', {}, 'Seront aussi supprimés définitivement :'),
                h('ul', { class: 'liste-infos' }, liste.map(t => h('li', {}, icone('supprimer'), t))))),
            h('label', { class: 'consentement' }, caseOk, 'Je comprends que ces données seront supprimées et que cette action est irréversible.'))
            : h('p', { class: 'muet' }, 'Aucune tentative n\'est liée. Cette action est irréversible.'));
    caseOk.addEventListener('change', () => { if (boutonOk.element) boutonOk.element.disabled = !caseOk.checked; });
    const r = await modale({
        titre, sousTitre, icone: 'alerte', ton: 'danger', contenu,
        actions: [{ texte: 'Annuler', style: 'secondaire', valeur: false }, boutonOk]
    });
    return r === true;
}

/** Accord « n élément(s) » en français. */
function pluriel(n, singulier, plurielTexte) {
    return n + ' ' + (n > 1 ? (plurielTexte || singulier + 's') : singulier);
}
