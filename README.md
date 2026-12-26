# JADIS

Jadis est une application Android en Kotlin et Jetpack Compose. Découvre 20 événements historiques par jour, avec un calendrier, des favoris, un quiz et deux widgets. La lecture fonctionne hors ligne, sans compte.

## Installer sur Android 8 ou plus récent

1. Ouvre la [dernière version](https://github.com/Hidefix24/JADIS/releases/latest) sur ton téléphone.
2. Télécharge le fichier `Jadis-….apk` de préférence en Wi-Fi.
3. Ouvre le fichier et confirme l’installation dans Android.

La version 0.6 met à jour Jadis 0.3 et 0.4. Les données de l’ancienne édition séparée Jadis Full restent dans cette application.

La première version publique (0.3) s’installe séparément de la version de test 0.2. Conserve la 0.2 pour garder accès à ses favoris et à son historique.

## Mises à jour

À l’ouverture, Jadis consulte GitHub une fois par jour après une vérification réussie. Tu peux aussi choisir **Calendrier → Vérifier les mises à jour**. Une nouvelle version se télécharge avec ton accord. Ouvre le fichier et choisis **Mettre à jour**. Les favoris et la progression restent sur le téléphone. La requête à GitHub ne contient aucune donnée de lecture.

## Compiler

Avec JDK 21, Gradle 9.6.1 et le SDK Android 37.1, indique le chemin du SDK dans `local.properties` ou via `ANDROID_HOME`, puis lance `gradle assembleDebug`. Une compilation locale possède sa propre signature et ne peut pas remplacer la version officielle.

Pour publier, augmente `versionCode` et `versionName` dans `app/build.gradle.kts`. Lance `gradle assembleRelease` et signe le fichier avec la clé privée de Jadis. Crée une version stable GitHub marquée comme dernière version, avec une étiquette de type `v0.6` et un seul fichier `Jadis-6.apk` où 6 correspond au `versionCode`. Garde l’identifiant `io.github.hidefix24.jadis`.

## Licence et sources

Le code de Jadis est sous [GPL v3](LICENSE) (GPL-3.0-only). Les textes et les illustrations de tiers conservent leurs licences respectives.

Le catalogue adapte des événements de [Wikipédia en français](https://fr.wikipedia.org/), avec des compléments et corrections. Les textes issus de Wikipédia sont proposés sous [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Les liens du catalogue dans `app/src/main/assets/anecdotes.json` renvoient aux sources. Les historiques des articles recensent leurs contributeurs. Les illustrations proviennent de vignettes associées aux articles. Consulter la fiche de chaque fichier pour les crédits et les conditions propres à l’image.
