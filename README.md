# ELECTRE I – Aide multicritère à la décision

Application Java (Swing, NetBeans) qui applique la méthode **ELECTRE I** pour choisir les meilleures alternatives selon plusieurs critères pondérés.

Projet du module **Systèmes d'Aide à la Décision** – Licence 3 ISIL.
Réalisé par **Oudinat Ines** et **Kaid Bouchra Sara** (groupe 7).

![Résultats de l'exercice 3](captures/resultats_exercice3.png)

## Fonctionnalités

- Saisie de la matrice de performances, du sens (MIN / MAX) et du poids de chaque critère
- Ajout / suppression d'alternatives et de critères (clic droit sur les tableaux)
- Remplissage aléatoire de la matrice ou import d'un fichier CSV
- Choix des seuils de concordance μc et de discordance μd
- Gestion des erreurs de saisie (case vide, texte, poids négatif, nom en double…)
- Affichage de la matrice normalisée, de δ, des matrices de concordance, discordance et surclassement (en vert / rouge)
- Recommandation (noyau du graphe), avec avertissement en cas de circuit
- Enregistrement des résultats en CSV (ouvrable avec Excel)
- Menu Aide (guide, format du fichier, à propos)

## La méthode

| Étape | Calcul |
|---|---|
| 0. Normalisation | G = (g − Min)/(Max − Min) pour MAX, (Max − g)/(Max − Min) pour MIN ; W = w / Σw |
| 1. Concordance | C(a,b) = Σ W des critères où G(a) ≥ G(b) |
| 2. Discordance | D(a,b) = max(G(b) − G(a)) / δ |
| 3. Surclassement | a S b ⇔ C(a,b) ≥ μc et D(a,b) ≤ μd |
| 4. Noyau | alternatives non surclassées, on retire celles qu'elles surclassent, on recommence |

## Lancer l'application

- Double-clic sur `livrable/ElectreI.jar` (Java 8 ou plus), ou `java -jar livrable/ElectreI.jar`
- Ou ouvrir le dossier dans NetBeans puis **Run**

## Fichier de données (CSV)

```
CRITERES;COUT;QUALITE;CONFORT
SENS;MIN;MAX;MAX
POIDS;3;2;1
SEUILS;0,6;0,5
A1;300;8;6
A2;250;7;7
```

Les lignes `SEUILS`, `MIN` et `MAX` sont facultatives. Exemples dans le dossier `exemples/` :
`exercice3_zones.csv` (exercice 3 du TD) donne δ = 0,970 et la recommandation z1, z2, z3, z4.

## Structure

```
src/SAD/main.java            démarrage
src/SAD/algo/Electre.java    calcul ELECTRE I
src/SAD/ui/Fenetre.java      interface (+ Fenetre.form pour le GUI Builder)
exemples/                    fichiers CSV de test
livrable/                    ElectreI.jar et manuel d'utilisation (PDF)
```
