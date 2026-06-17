# DATA_MINING — Détection des doublons de noms

---

## 1. 🧭 Overview

| Field | Description |
|-------|-------------|
| **Project name** | `DATA_MINING` |
| **One-line description** | Application Java de détection de doublons dans des paires de noms latins et arabes via similarité textuelle et clustering hiérarchique. |
| **Problem it solves** | Les bases de données de noms contiennent souvent des variantes orthographiques (accents, translittérations, formes arabes équivalentes) qui représentent la même personne. Ce projet identifie automatiquement ces doublons potentiels. |
| **Target users** | Étudiants et chercheurs en data mining ; gestionnaires de données traitant des référentiels de noms bilingues (latin / arabe). |
| **Current status** | **MVP** — fonctionnel en local (interface JavaFX + mode console), sans base de données ni déploiement cloud. |

---

## 2. 🏗️ Architecture

### Tech stack

| Layer | Technology |
|-------|------------|
| **Language** | Java 17 |
| **UI** | JavaFX 21 (`javafx-controls`) |
| **Build** | Maven 3.x |
| **Data source** | Fichiers CSV (UTF-8) — pas de base de données |
| **Backend / API** | Aucun — application desktop monolithique |
| **Infra / Hosting** | Exécution locale uniquement |
| **External APIs** | Aucune |

### High-level architecture

```mermaid
flowchart TB
    subgraph UI["Interface utilisateur"]
        App["App.java (JavaFX)"]
        Main["Main.java (Console)"]
    end

    subgraph IO["Entrée / Sortie"]
        CSV["CSVReader.java"]
        File["Fichier CSV UTF-8"]
    end

    subgraph Model["Modèle"]
        NR["NameRecord"]
    end

    subgraph Utils["Utilitaires"]
        SN["StringNormalizer"]
        LD["LevenshteinDistance"]
    end

    subgraph Clustering["Clustering"]
        DM["DistanceMatrix"]
        HC["HierarchicalClustering"]
        CL["Cluster"]
    end

    File --> CSV
    App --> CSV
    Main --> CSV
    CSV --> NR
    NR --> DM
    SN --> DM
    LD --> DM
    DM --> HC
    HC --> CL
    CL --> App
    CL --> Main
```

### ASCII pipeline

```
CSV (latin_name, arabic_name)
        │
        ▼
   CSVReader ──► List<NameRecord>
        │
        ▼
 StringNormalizer (latin + arabic)
        │
        ▼
 LevenshteinDistance (similarité par champ)
        │
        ▼
 DistanceMatrix (moyenne latin + arabic)
        │
        ▼
 HierarchicalClustering (CHA, average linkage)
        │
        ▼
 Clusters de doublons (taille > 1)
```

### Key design decisions

| Decision | Rationale |
|----------|-----------|
| **Similarité combinée** `(latin + arabic) / 2` | Un doublon doit être proche dans les deux écritures, pas seulement dans l'une. |
| **Normalisation avant comparaison** | Réduit le bruit (accents, tatweel, variantes d'alif en arabe). |
| **CHA avec average linkage** | Approche classique en data mining, simple à expliquer et à implémenter pour un projet universitaire. |
| **Seuil de similarité (0.85)** | Arrêt des fusions lorsque la similarité inter-clusters devient trop faible. |
| **Pas de base de données** | Le dataset est fourni par l'utilisateur via CSV ; réduit la complexité du MVP. |
| **Deux points d'entrée** (JavaFX + console) | UI pour démonstration ; console pour tests rapides et scripts. |
| **ID auto-généré** | Support du format `latin_name,arabic_name` sans colonne `id`. |

---

## 3. 📁 Project Structure

```
detection_des_doublons/
├── arabic_names_clean.csv          # Dataset utilisateur (exemple, hors projet Maven)
└── DATA_MINING/
    ├── pom.xml                     # Configuration Maven, dépendances, plugins
    ├── PROJECT.md                  # Ce document
    └── src/main/java/com/doublons/
        ├── Main.java               # Point d'entrée console
        ├── model/
        │   └── NameRecord.java     # Entité : id, latinName, arabicName
        ├── utils/
        │   ├── StringNormalizer.java   # Normalisation latin / arabe
        │   └── LevenshteinDistance.java # Distance et similarité
        ├── io/
        │   └── CSVReader.java      # Lecture CSV UTF-8
        ├── clustering/
        │   ├── DistanceMatrix.java       # Matrice de similarité
        │   ├── Cluster.java              # Groupe d'enregistrements
        │   └── HierarchicalClustering.java # CHA (average linkage)
        └── ui/
            └── App.java            # Interface JavaFX
```

### Role of each module

| Module | Package | Role |
|--------|---------|------|
| **model** | `com.doublons.model` | Structure de données centrale (`NameRecord`). |
| **utils** | `com.doublons.utils` | Prétraitement textuel et calcul de similarité. |
| **io** | `com.doublons.io` | Import des données depuis un fichier CSV. |
| **clustering** | `com.doublons.clustering` | Construction de la matrice et regroupement hiérarchique. |
| **ui** | `com.doublons.ui` | Interface graphique de sélection de fichier et affichage des résultats. |
| **Main** | `com.doublons` | Mode console pour tests et démonstration en ligne de commande. |

---

## 4. ⚙️ Setup & Installation

### Prerequisites

| Requirement | Version |
|-------------|---------|
| **JDK** | 17+ |
| **Maven** | 3.6+ |
| **OS** | Windows / Linux / macOS (JavaFX requis pour l'UI) |

> Aucune variable d'environnement `.env` n'est nécessaire. Le projet n'utilise pas de fichier `.env`.

### Step-by-step local setup

```bash
# 1. Cloner ou ouvrir le projet
cd "detection_des_doublons/DATA_MINING"

# 2. Compiler
mvn compile

# 3a. Lancer l'interface graphique (recommandé)
mvn javafx:run

# 3b. Lancer le mode console avec un fichier CSV
mvn exec:java "-Dexec.args=../arabic_names_clean.csv"
```

### Dataset placement

Le fichier CSV peut être placé **n'importe où** sur le disque. Emplacement courant pour ce projet :

```
detection_des_doublons/arabic_names_clean.csv
```

Dans l'interface JavaFX, utilisez **Choisir fichier CSV** pour le sélectionner.

### Supported CSV formats

**Format principal (dataset actuel) :**

```csv
latin_name,arabic_name
Aali,عالي
Aaliyah,عالية
```

**Format alternatif (avec identifiant) :**

```csv
id,latin_name,arabic_name
1,Ahmed,أحمد
```

- Encodage : **UTF-8**
- En-tête obligatoire (première ligne ignorée)
- Lignes vides ignorées
- Si pas de colonne `id`, un identifiant séquentiel est généré automatiquement

---

## 5. 🚀 Features

### Implemented

| Feature | Description |
|---------|-------------|
| **Lecture CSV UTF-8** | Support des caractères arabes et des deux formats de colonnes. |
| **Normalisation latin** | Minuscules, trim, suppression des accents, espaces multiples. |
| **Normalisation arabe** | Trim, suppression du tatweel (ـ), أ/إ/آ→ا, ة→ه, ى→ي. |
| **Distance de Levenshtein** | Distance d'édition et score de similarité (0.0 – 1.0). |
| **Similarité combinée** | Moyenne des similarités latin et arabe. |
| **Clustering hiérarchique (CHA)** | Average linkage, arrêt au seuil 0.85. |
| **Interface JavaFX** | Sélection de fichier, lancement de détection, affichage des groupes de doublons. |
| **Mode console** | Chemin CSV en argument ou saisie interactive, test Levenshtein, affichage des clusters. |

### Planned / In progress

| Feature | Status |
|---------|--------|
| Seuil de similarité configurable dans l'UI | Non implémenté (valeur fixe 0.85) |
| Export des résultats (CSV / JSON) | Non implémenté |
| Tests unitaires automatisés | Non implémenté |
| Support des noms contenant des virgules (CSV quoted) | Non implémenté |

### Known bugs & limitations

| Limitation | Impact |
|------------|--------|
| **Seuil fixe (0.85)** | Pas de réglage depuis l'interface sans modifier le code. |
| **Parsing CSV simple** | `split(",")` — les champs contenant des virgules non quotées peuvent être mal lus. |
| **Complexité O(n²)** | La matrice de similarité et le clustering ralentissent sur de très grands jeux de données. |
| **Console Windows** | L'arabe peut s'afficher en `????` en terminal ; l'UI JavaFX affiche correctement l'arabe. |
| **Pas de persistance** | Les résultats ne sont pas sauvegardés automatiquement. |
| **Dataset répétitif** | `arabic_names_clean.csv` contient des blocs répétés (~1196 lignes) ; peut produire beaucoup de groupes de doublons. |

---

## 6. 🔌 API / Integrations

### Internal API

Ce projet est une **application desktop** sans serveur HTTP. Les « interfaces » internes sont des classes Java publiques :

| Class | Method | Description |
|-------|--------|-------------|
| `CSVReader` | `read(String filePath)` | Lit un CSV et retourne `List<NameRecord>`. |
| `LevenshteinDistance` | `distance(s1, s2)` | Distance de Levenshtein entre deux chaînes. |
| `LevenshteinDistance` | `similarity(s1, s2)` | Similarité normalisée [0.0, 1.0]. |
| `StringNormalizer` | `normalizeLatin(s)` | Normalise un nom latin. |
| `StringNormalizer` | `normalizeArabic(s)` | Normalise un nom arabe. |
| `DistanceMatrix` | `computeSimilarity(r1, r2)` | Similarité combinée entre deux enregistrements. |
| `DistanceMatrix` | `getSimilarity(i, j)` | Similarité entre indices de la matrice. |
| `HierarchicalClustering` | `cluster()` | Retourne tous les clusters après CHA. |
| `HierarchicalClustering` | `findDuplicates()` | Retourne uniquement les clusters avec > 1 membre. |

### External APIs & services

| Service | Usage |
|---------|-------|
| — | Aucun service externe |

### Authentication

| Mechanism | Usage |
|-----------|-------|
| — | Aucune authentification (application locale, fichier local) |

---

## 7. 🗃️ Database / Data Models

### Pas de base de données

Les données sont chargées en mémoire depuis un fichier CSV. Aucune table SQL ni ORM.

### Main entity: `NameRecord`

| Field | Type | Description |
|-------|------|-------------|
| `id` | `int` | Identifiant unique (colonne CSV ou auto-généré) |
| `latinName` | `String` | Nom en écriture latine / translittération |
| `arabicName` | `String` | Nom en écriture arabe |

### Derived structures

| Structure | Description |
|-----------|-------------|
| `DistanceMatrix` | Matrice `double[n][n]` des similarités combinées |
| `Cluster` | Liste d'indices + liste de `NameRecord` fusionnés |

### Textual ERD

```
┌─────────────────┐
│   NameRecord    │
├─────────────────┤
│ id (PK)         │
│ latinName       │
│ arabicName      │
└────────┬────────┘
         │ 1
         │ composé de
         ▼ N
┌─────────────────┐
│     Cluster     │
├─────────────────┤
│ memberIndices[] │
│ members[]       │
└─────────────────┘
```

### Example dataset

Fichier : `arabic_names_clean.csv` (~1196 enregistrements)

```csv
latin_name,arabic_name
Aali,عالي
Aaminah,آمنة
Abd al-Rahman,عبد الرحمٰن
```

---

## 8. 🧪 Testing

### How to run tests

```bash
# Compilation (vérifie que le code compile)
mvn compile

# Test manuel — mode console
mvn exec:java "-Dexec.args=../arabic_names_clean.csv"

# Test manuel — interface graphique
mvn javafx:run
```

> **Aucun framework de test** (JUnit, TestNG) n'est configuré actuellement. `mvn test` ne exécute pas de tests applicatifs.

### Coverage status

| Area | Status |
|------|--------|
| Unit tests | ❌ Non présents |
| Integration tests | ❌ Non présents |
| Manual testing | ✅ Validé sur `arabic_names_clean.csv` (1196 enregistrements lus) |

### Key manual test cases

| Test case | Expected result |
|-----------|-------------------|
| Lecture CSV 2 colonnes | 1196 `NameRecord` avec IDs 1..N |
| Normalisation `Aaminah` / `Aamina` | Similarité élevée après normalisation arabe |
| Noms identiques latin + arabe | Similarité combinée = 1.0 |
| Seuil 0.85 | Fusion arrêtée quand similarité inter-clusters < 0.85 |
| Fichier inexistant | Message d'erreur (UI ou console) |
| UI FileChooser | Chemin affiché, résultats dans TextArea |

---

## 9. 🚢 Deployment

### Hosting platform

| Platform | Status |
|----------|--------|
| Local desktop | ✅ Supporté |
| Vercel / Railway / VPS | ❌ Non applicable (pas une application web) |

### Build commands

```bash
# Compiler
mvn compile

# Créer le JAR (sans packaging JavaFX natif)
mvn package
```

### Run commands (production-like local)

```bash
# Interface graphique
mvn javafx:run

# Console
mvn exec:java "-Dexec.args=chemin/vers/dataset.csv"
```

### CI/CD

| Pipeline | Status |
|----------|--------|
| GitHub Actions / GitLab CI | ❌ Non configuré |

Pour un déploiement distribué, il faudrait ajouter `jpackage` ou `javafx-maven-plugin` avec un runtime embarqué (non implémenté).

---

## 10. 👥 Team & Contributions

### Team

| Role | Description |
|------|-------------|
| **Developer / Student** | Projet réalisé dans le cadre du Master M2I-S2 — module Data Mining |
| **Supervisor** | À compléter par l'équipe projet |
| **Institution** | Master 2025–2027, M2I-S2 |

### Academic context

- **Course** : Data Mining (`M2I-S2`)
- **Topic** : Détection de doublons par similarité textuelle et clustering hiérarchique agglomératif (CHA)
- **Dataset** : `arabic_names_clean.csv` — paires de noms latins et arabes

### How to contribute

```bash
# 1. Créer une branche
git checkout -b feature/nom-descriptif

# 2. Modifier le code et compiler
mvn compile

# 3. Tester manuellement (console ou JavaFX)

# 4. Commit et Pull Request
git commit -m "Description claire du changement"
```

**Branch naming suggestions :** `feature/`, `fix/`, `docs/`

**PR checklist :**
- [ ] `mvn compile` réussit
- [ ] Test manuel sur un CSV valide
- [ ] Commentaires en français conservés
- [ ] Pas de fichier CSV d'exemple ajouté sans accord

---

## 11. 📎 References & Resources

### Key libraries

| Library | Version | Purpose |
|---------|---------|---------|
| [OpenJFX](https://openjfx.io/) | 21.0.1 | Interface graphique |
| [Maven Compiler Plugin](https://maven.apache.org/plugins/maven-compiler-plugin/) | 3.11.0 | Compilation Java 17 |
| [JavaFX Maven Plugin](https://github.com/openjfx/javafx-maven-plugin) | 0.0.8 | Lancement de l'UI |
| [Exec Maven Plugin](https://www.mojohaus.org/exec-maven-plugin/) | 3.1.0 | Lancement du mode console |

### Algorithms & concepts

| Topic | Reference |
|-------|-----------|
| **Levenshtein distance** | Distance d'édition (1965) — mesure de similarité entre chaînes |
| **Hierarchical Agglomerative Clustering (CHA)** | Clustering bottom-up avec critère de liaison |
| **Average linkage** | Similarité moyenne entre tous les paires inter-clusters |
| **Arabic text normalization** | Unification des variantes orthographiques (alif, ta marbuta, alif maqsura) |

### Inspiration & similar projects

| Project / Tool | Relation |
|----------------|----------|
| **Record linkage / Entity resolution** | Domaine général de la déduplication de données |
| **OpenRefine** | Outil de nettoyage et clustering de données textuelles |
| **Zingg** | Entity resolution open-source (plus avancé) |

### Academic papers (suggested reading)

- Levenshtein, V. I. (1966). *Binary codes capable of correcting deletions, insertions, and reversals.*
- Christen, P. (2012). *Data Matching: Concepts and Techniques for Record Linkage, Entity Resolution, and Duplicate Detection.*
- Elmagarmid, A. K., Ipeirotis, P. G., & Verykios, V. S. (2007). *Duplicate Record Detection: A Survey.*

### Project documentation

| Document | Location |
|----------|----------|
| Ce fichier | `DATA_MINING/PROJECT.md` |
| Configuration Maven | `DATA_MINING/pom.xml` |
| Dataset exemple | `../arabic_names_clean.csv` |

---

*Last updated: June 2026*
