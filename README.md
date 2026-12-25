# JADIS

Découvre 20 événements historiques par jour, avec un calendrier, des favoris, un quiz et deux widgets. La lecture fonctionne hors ligne, sans compte.

## Installer sur Android 8 ou plus récent

1. Ouvre la [dernière version](https://github.com/Hidefix24/JADIS/releases/latest) sur ton téléphone.
2. Télécharge le fichier `Jadis-….apk` de préférence en Wi-Fi.
3. Ouvre le fichier et confirme l’installation dans Android.

La première version publique (0.3) s’installe séparément de la version de test 0.2. Conserve la 0.2 pour garder accès à ses favoris et à son historique.

## Mises à jour

À l’ouverture, Jadis consulte GitHub une fois par jour après une vérification réussie. Tu peux aussi choisir **Calendrier → Vérifier les mises à jour**. Une nouvelle version se télécharge avec ton accord. Ouvre le fichier et choisis **Mettre à jour**. Les favoris et la progression restent sur le téléphone. La requête à GitHub ne contient aucune donnée de lecture.

## Blood et Android

Depuis la 0.4, le moteur [Blood](blood/src) calcule l’index des histoires du jour, les anniversaires, les séries de lecture, la durée des mois, la rotation des widgets, le jour du rappel, les choix du quiz et les règles de mise à jour. Kotlin et Jetpack Compose gèrent l’affichage, le stockage, le réseau et les services Android.

La bibliothèque Blood est chargée sur les appareils ARM64 à partir d’Android 9. Sur les appareils incompatibles, les calculs utilisent la version Kotlin. Voir la [licence de Blood](blood/LICENSE-Blood.txt).

## Compiler

1. Utilise JDK 21, Gradle 9.6.1, le SDK Android 37.1 et le NDK 27.2.12479018. Renseigne `ANDROID_HOME` et `ANDROID_NDK_HOME`.
2. Installe [Blood 0.0.23](https://github.com/anomalyco/blood/releases/tag/v0.0.23). Place son dossier `bin` dans le PATH ou indique le chemin de l’exécutable dans `BLOOD_BIN`.
3. Dans `blood`, lance `blood test --engine vm`, `blood check` et `blood lint`.
4. À la racine, lance `gradle assembleDebug`. Gradle compile aussi la bibliothèque Blood. Une compilation locale possède sa propre signature et ne peut pas remplacer la version officielle.

Pour publier, augmente `versionCode` et `versionName` dans `app/build.gradle.kts`. Lance `gradle assembleRelease` et signe le fichier avec la clé privée de Jadis. Crée une version stable GitHub marquée comme dernière version, avec une étiquette de type `v0.3` et un seul fichier `Jadis-3.apk` où 3 correspond au `versionCode`. Garde l’identifiant `io.github.hidefix24.jadis`.

## Licence et sources

Le code de Jadis est sous [GPL v3](LICENSE) (GPL-3.0-only). Les textes et les illustrations de tiers conservent leurs licences respectives.

Le catalogue adapte des événements de [Wikipédia en français](https://fr.wikipedia.org/), avec des compléments et corrections. Les textes issus de Wikipédia sont proposés sous [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Les liens du catalogue dans `app/src/main/assets/anecdotes.json` renvoient aux sources. Les historiques des articles recensent leurs contributeurs. Les illustrations proviennent de vignettes associées aux articles. Consulter la fiche de chaque fichier pour les crédits et les conditions propres à l’image.
