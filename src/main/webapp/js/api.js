'use strict';
/* Client HTTP : envoie le jeton CSRF sur chaque POST et convertit les erreurs en exceptions. */
const OSE = { csrf: null, utilisateur: null, espaces: {} };

function versParametres(donnees) {
    const p = new URLSearchParams();
    for (const [cle, valeur] of Object.entries(donnees || {})) {
        if (valeur === undefined || valeur === null) continue;
        if (Array.isArray(valeur)) valeur.forEach(v => p.append(cle, v));
        else p.append(cle, valeur);
    }
    return p;
}

async function api(methode, url, donnees) {
    const options = { method: methode, credentials: 'same-origin', headers: {} };
    if (methode !== 'GET') {
        options.headers['X-CSRF-Token'] = OSE.csrf || '';
        if (donnees instanceof FormData) {
            options.body = donnees;
        } else {
            options.headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
            options.body = (donnees instanceof URLSearchParams ? donnees : versParametres(donnees)).toString();
        }
    }
    let reponse;
    try {
        reponse = await fetch(url, options);
    } catch (e) {
        const err = new Error('Serveur injoignable. Vérifiez votre connexion.');
        err.status = 0;
        throw err;
    }
    const texte = await reponse.text();
    let corps = null;
    try { corps = texte ? JSON.parse(texte) : null; } catch (e) { corps = null; }
    if (!reponse.ok) {
        const err = new Error(corps && corps.erreur ? corps.erreur : 'Erreur ' + reponse.status);
        err.status = reponse.status;
        throw err;
    }
    return corps;
}
