# Publier le projet sur GitHub

1. Créer un dépôt vide sur https://github.com/new (ex. `online-examination-system`), sans README ni .gitignore.
2. Dans le dossier du projet :

```bash
git init -b main
git add .
git commit -m "L3 : code source Java du projet Online Examination System"
git remote add origin https://github.com/<votre-compte>/online-examination-system.git
git push -u origin main
```

3. Ajouter le binôme : *Settings → Collaborators → Add people*.
4. Travailler par branches (`feature/...`) puis *Pull Request* vers `main`. Le workflow
   `.github/workflows/ci.yml` compile et exécute les tests à chaque `push`.

⚠️ Ne publiez jamais `src/main/resources/local.properties` (mot de passe MySQL) : il est déjà exclu par `.gitignore`.
Vérifiez avec `git status` avant le premier commit.
