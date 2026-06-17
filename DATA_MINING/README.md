# Détection de doublons de noms arabes et latins

Application Java de **data mining** pour identifier les doublons potentiels dans un référentiel bilingue (translittération latine + écriture arabe). Le projet combine **normalisation textuelle**, **distance de Levenshtein** et **clustering hiérarchique agglomératif (CHA)**.

> Projet réalisé dans le cadre du Master M2I-S2 — module *Data Mining*.

---

## Fonctionnalités

- Lecture de fichiers CSV UTF-8 (`latin_name`, `arabic_name`)
- Normalisation des noms latins (accents, casse, apostrophe) et arabes (tatweel, variantes d'alif, ta marbuta…)
- Calcul de similarité combinée : `(latin + arabe) / 2`
- Clustering hiérarchique avec 3 méthodes de linkage : **Single**, **Complete**, **Average**
- Seuil de similarité configurable (défaut : **0.8**)
- Interface graphique **JavaFX** (FileChooser, slider, dendrogramme TreeView)
- Mode **console** pour tests et scripts

---

## Stack technique

| Composant | Version |
|-----------|---------|
| Java | 17 |
| JavaFX | 21.0.2 |
| Maven | 3.6+ |
| Build | `javafx-maven-plugin`, `exec-maven-plugin` |

---

## Structure du dépôt

```
.
├── README.md                  # Ce fichier
├── PROJET_CONTEXT.md          # Documentation complète (code + résultats)
├── PROJECT.md                 # Documentation technique détaillée
├── arabic_names_clean.csv     # Dataset principal (~1196 noms)
├── TEST.csv                   # Sous-ensemble de test (~316 noms)
└── DATA_MINING/               # Projet Maven
    ├── pom.xml
    └── src/main/java/com/doublons/
        ├── Main.java          # Entrée console
        ├── model/             # NameRecord
        ├── utils/             # StringNormalizer, LevenshteinDistance
        ├── io/                  # CSVReader
        ├── clustering/        # CHA, DistanceMatrix, DendrogramNode…
        └── ui/                  # App.java (JavaFX)
```

---

## Prérequis

- **JDK 17** ou supérieur
- **Maven 3.6+**

---

## Installation et lancement

```bash
cd DATA_MINING

# Compiler
mvn compile

# Interface graphique
mvn javafx:run

# Mode console — dataset de test (rapide)
mvn exec:java "-Dexec.args=../TEST.csv"

# Mode console — dataset complet
mvn exec:java "-Dexec.args=../arabic_names_clean.csv"
```

Dans l'interface JavaFX, cliquez sur **Choisir fichier CSV** pour sélectionner votre propre fichier.

---

## Format du CSV

```csv
latin_name,arabic_name
Mohammed,محمد
Muhammad,محمد
Akilah,"عقيلة, عاقلة"
```

- Encodage **UTF-8**
- En-tête obligatoire
- Colonne `id` optionnelle (sinon IDs auto-générés)
- Champs entre guillemets supportés

Format alternatif : `id,latin_name,arabic_name`

---

## Algorithme

1. **Normalisation** des chaînes latin et arabe
2. **Similarité Levenshtein** sur chaque champ
3. **Similarité finale** = moyenne des deux scores
4. **CHA** : fusion des clusters les plus similaires tant que le score ≥ seuil
5. **Doublons** = clusters contenant au moins 2 enregistrements

---

## Résultats (seuil 0.8, linkage Average)

| Dataset | Enregistrements | Groupes de doublons | Temps approx. |
|---------|-----------------|---------------------|---------------|
| `TEST.csv` | 316 | 73 | ~15–20 s |
| `arabic_names_clean.csv` | 1196 | 200 | ~50–80 s |

> Pour les tests interactifs, préférez `TEST.csv`. Le dataset complet contient des blocs répétés et le calcul est plus long.

---

## Documentation

| Fichier | Contenu |
|---------|---------|
| [PROJET_CONTEXT.md](PROJET_CONTEXT.md) | Contexte complet, code source, configuration, résultats, difficultés |
| [PROJECT.md](PROJECT.md) | Architecture, setup, features, limitations |

---

## Limitations connues

- Complexité **O(n²)** — ralentissement au-delà de ~1000 noms
- Pas de ground-truth → pas de métriques accuracy / F1
- Affichage arabe limité dans le terminal Windows (OK dans JavaFX)

---

## Auteur

Master 2025–2027 — M2I-S2 — Data Mining
