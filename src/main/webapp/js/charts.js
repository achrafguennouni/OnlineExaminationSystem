'use strict';
/* Graphiques SVG sans bibliothèque externe (compatibles CSP) : histogramme des notes et réussite par question.
   Une seule série (pas de légende), barres fines à extrémité arrondie, grille discrète, info-bulle au survol. */

function infoBulle(conteneur) {
    const bulle = h('div', { class: 'info-bulle', role: 'tooltip' });
    conteneur.append(bulle);
    return {
        montrer(x, y, titre, texte) {
            vider(bulle);
            bulle.append(h('strong', {}, titre), texte);
            bulle.style.left = x + 'px';
            bulle.style.top = y + 'px';
            bulle.classList.add('visible');
        },
        cacher() { bulle.classList.remove('visible'); }
    };
}

/** Chemin d'une barre verticale : coins supérieurs arrondis (4px), base carrée. */
function cheminBarre(x, y, l, haut) {
    const r = Math.min(4, l / 2, haut);
    if (haut <= 0) return '';
    return `M${x},${y + haut}V${y + r}Q${x},${y} ${x + r},${y}H${x + l - r}Q${x + l},${y} ${x + l},${y + r}V${y + haut}Z`;
}

function graduations(max) {
    if (max <= 5) return Array.from({ length: max + 1 }, (_, i) => i);
    const pas = Math.ceil(max / 4);
    const t = [];
    for (let v = 0; v <= max + pas - 1; v += pas) t.push(v);
    return t;
}

/**
 * Histogramme des notes. classes = [{min, max, libelle, effectif}] (calculées par le serveur).
 */
function histogrammeNotes(classes, bareme) {
    const conteneur = h('div', { class: 'graphique' });
    const total = classes.reduce((a, c) => a + c.effectif, 0);
    if (!total) {
        conteneur.append(etatVide('graphique', 'Pas encore de note', 'L\'histogramme apparaîtra après la correction des premières copies.'));
        return conteneur;
    }
    const L = 640, H = 270, m = { g: 38, d: 12, h: 18, b: 46 };
    const lp = L - m.g - m.d, hp = H - m.h - m.b;
    const maxEff = Math.max(...classes.map(c => c.effectif));
    const ticks = graduations(maxEff);
    const yMax = ticks[ticks.length - 1] || 1;
    const bande = lp / classes.length;
    const largeur = Math.min(bande - 6, 40);
    const y = v => m.h + hp - (v / yMax) * hp;
    const svg = s('svg', { viewBox: `0 0 ${L} ${H}`, role: 'img', 'aria-label': 'Histogramme des notes : nombre d\'étudiants par intervalle de notes' });
    ticks.forEach(t => {
        svg.append(s('line', { class: t === 0 ? 'axe' : 'grille-axe', x1: m.g, x2: L - m.d, y1: y(t), y2: y(t) }));
        svg.append(s('text', { class: 'texte-axe', x: m.g - 8, y: y(t) + 4, 'text-anchor': 'end' }, String(t)));
    });
    const bulle = infoBulle(conteneur);
    classes.forEach((c, i) => {
        const x = m.g + i * bande + (bande - largeur) / 2;
        const hauteur = (c.effectif / yMax) * hp;
        const barre = s('path', { class: 'barre', d: cheminBarre(x, y(c.effectif), largeur, hauteur) });
        svg.append(barre);
        if (c.effectif > 0) {
            svg.append(s('text', { class: 'etiquette', x: x + largeur / 2, y: y(c.effectif) - 6, 'text-anchor': 'middle' }, String(c.effectif)));
        }
        svg.append(s('text', { class: 'texte-axe', x: m.g + i * bande + bande / 2, y: H - m.b + 16, 'text-anchor': 'middle' }, c.libelle));
        const zone = s('rect', { class: 'zone-survol', x: m.g + i * bande, y: m.h, width: bande, height: hp });
        zone.addEventListener('mouseenter', () => {
            barre.classList.add('survol');
            const r = svg.getBoundingClientRect(), echelle = r.width / L;
            bulle.montrer((x + largeur / 2) * echelle, Math.max(8, y(c.effectif)) * echelle,
                'Notes ' + c.libelle + ' / ' + nombre(bareme),
                c.effectif + ' étudiant' + (c.effectif > 1 ? 's' : '') + ' · ' + nombre(100 * c.effectif / total) + ' %');
        });
        zone.addEventListener('mouseleave', () => { barre.classList.remove('survol'); bulle.cacher(); });
        svg.append(zone);
    });
    svg.append(s('text', { class: 'titre-axe', x: m.g + lp / 2, y: H - 6, 'text-anchor': 'middle' }, 'Note obtenue (sur ' + nombre(bareme) + ')'));
    svg.append(s('text', { class: 'titre-axe', x: 12, y: m.h + hp / 2, 'text-anchor': 'middle', transform: `rotate(-90 12 ${m.h + hp / 2})` }, 'Étudiants'));
    conteneur.append(svg);
    return conteneur;
}

const NIVEAUX = {
    DIFFICILE: ['Difficile', 'rouge', 'alerte'], MOYENNE: ['Moyenne', 'orange', 'cible'],
    FACILE: ['Facile', 'vert', 'succes'], NON_EVALUEE: ['Non évaluée', '', 'sablier']
};
function badgeNiveau(niveau) {
    const [libelle, couleur, ic] = NIVEAUX[niveau] || NIVEAUX.NON_EVALUEE;
    return badge(libelle, couleur, ic);
}

/** Taux de réussite par question : barres horizontales, repère à 50 % (seuil « difficile »). */
function barresReussite(stats, seuil) {
    const conteneur = h('div', { class: 'graphique' });
    if (!stats.length) { conteneur.append(etatVide('graphique', 'Aucune question')); return conteneur; }
    const liste = h('div', { class: 'barres-questions' });
    const bulle = infoBulle(conteneur);
    stats.forEach((q, i) => {
        const remplissage = h('div', { class: 'remplissage ' + (q.niveau || '').toLowerCase() });
        const piste = h('div', { class: 'piste', role: 'img', 'aria-label': 'Taux de réussite ' + pourcent(q.tauxReussite) },
            remplissage, h('div', { class: 'repere' }));
        const ligne = h('div', { class: 'barre-question' },
            h('div', { class: 'libelle' }, h('span', { class: 'enonce-court', title: q.enonce }, 'Q' + (i + 1) + '. ' + q.enonce),
                h('span', { class: 'meta' }, q.typeLibelle + ' · ' + nombre(q.points) + ' pt' + (q.nbEnAttente ? ' · ' + q.nbEnAttente + ' à corriger' : ''))),
            piste,
            h('div', { class: 'valeur' }, pourcent(q.tauxReussite), badgeNiveau(q.niveau)));
        ligne.addEventListener('mouseenter', () => {
            const rc = conteneur.getBoundingClientRect(), rp = piste.getBoundingClientRect();
            const ratio = q.tauxReussite === null ? 0 : q.tauxReussite / 100;
            bulle.montrer(rp.left - rc.left + rp.width * ratio, rp.top - rc.top,
                'Q' + (i + 1) + ' · ' + pourcent(q.tauxReussite) + ' de réussite',
                q.nbReussites + ' / ' + q.nbEvaluees + ' copie(s) réussie(s) · ' + q.nbSansReponse + ' sans réponse');
        });
        ligne.addEventListener('mouseleave', () => bulle.cacher());
        liste.append(ligne);
        requestAnimationFrame(() => requestAnimationFrame(() => { remplissage.style.width = (q.tauxReussite || 0) + '%'; }));
    });
    conteneur.append(liste, h('div', { class: 'legende' },
        h('span', {}, h('i', { class: 'difficile' }), 'Difficile (< ' + seuil + ' %)'),
        h('span', {}, h('i', { class: 'moyenne' }), 'Moyenne (' + seuil + '–75 %)'),
        h('span', {}, h('i', { class: 'facile' }), 'Facile (≥ 75 %)'),
        h('span', {}, h('i', { class: 'repere' }), 'Seuil de ' + seuil + ' %')));
    return conteneur;
}
