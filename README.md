<p align="center">
  <img src="docs/jadis.png" width="112" height="112" alt="La chouette de Jadis intégrée dans la lettre J">
</p>

# JADIS

**Que s’est-il passé à cette date dans les années passées ?** Découvre 20 événements par jour, en français et hors ligne, sans créer de compte.

**[Télécharger Jadis 0.7 pour Android](https://github.com/Hidefix24/JADIS/releases/download/v0.7/Jadis-7.apk)** · [Toutes les versions](https://github.com/Hidefix24/JADIS/releases)

## Explorer les histoires

- Balaye les cartes pour parcourir les événements du jour. Le calendrier donne accès aux 7 320 fiches, y compris celles du 29 février.
- Enregistre tes favoris et teste ta mémoire avec un quiz sur les histoires lues ces sept derniers jours.
- Ajoute un des deux widgets à ton écran d’accueil ou choisis l’heure du rappel dans le calendrier.

## Installer sur Android 8 ou plus récent

1. Sur ton téléphone, télécharge le fichier `Jadis-7.apk` avec le lien ci-dessus, de préférence en Wi-Fi.
2. Ouvre le fichier et confirme l’installation dans Android.

Jadis 0.7 remplace l’ancienne icône par la chouette en forme de J. Elle met à jour les versions officielles de Jadis depuis la 0.3 en conservant les favoris et la progression. Les données de l’ancienne édition Jadis Full restent séparées.

La première version publique (0.3) s’installe séparément de la version de test 0.2. Conserve la 0.2 pour garder accès à ses favoris et à son historique.

## Mises à jour

À l’ouverture, Jadis consulte GitHub une fois par jour après une vérification réussie. Tu peux aussi choisir **Calendrier → Vérifier les mises à jour**. Une nouvelle version se télécharge avec ton accord. Ouvre le fichier et choisis **Mettre à jour**. Les favoris et la progression restent sur le téléphone. La requête à GitHub ne contient aucune donnée de lecture.

## Code et ressources

L’application utilise Kotlin et Jetpack Compose. Le dossier [app](app) contient le code, les tests et les ressources Android. Les [outils de préparation du catalogue](tools) sont écrits en Python. L’icône est disponible en [SVG](docs/jadis.svg) et en [PNG](docs/jadis.png).

## Compiler

Avec JDK 21, Gradle 9.6.1 et le SDK Android 37.1, indique le chemin du SDK dans `local.properties` ou via `ANDROID_HOME`, puis lance `gradle assembleDebug`. Une compilation locale possède sa propre signature et ne peut pas remplacer la version officielle.

Pour publier, augmente `versionCode` et `versionName` dans `app/build.gradle.kts`. Lance `gradle assembleRelease` et signe le fichier avec la clé privée de Jadis. Crée une version stable GitHub marquée comme dernière version, avec une étiquette de type `v0.7` et un seul fichier `Jadis-7.apk` où 7 correspond au `versionCode`. Garde l’identifiant `io.github.hidefix24.jadis`.

## Licence et sources

Le code de Jadis est sous [GPL v3](LICENSE) (GPL-3.0-only). Les textes et les illustrations de tiers conservent leurs licences respectives.

Le catalogue adapte des événements de [Wikipédia en français](https://fr.wikipedia.org/), avec des compléments et corrections. Les textes issus de Wikipédia sont proposés sous [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Les liens du catalogue dans `app/src/main/assets/anecdotes.json` renvoient aux sources. Les historiques des articles recensent leurs contributeurs. Les illustrations proviennent de vignettes associées aux articles. Consulter la fiche de chaque fichier pour les crédits et les conditions propres à l’image.
