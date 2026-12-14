package SAD.ui;

import SAD.algo.Electre;
import java.awt.Color;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

public class Fenetre extends javax.swing.JFrame {
    private DefaultTableModel modelePerf;
    private DefaultTableModel modeleCriteres;

    private static final Color VERT = new Color(200, 230, 201);
    private static final Color ROUGE = new Color(255, 205, 210);

    private Electre.Resultat dernierResultat;
    private String[] derniersNoms;

    public Fenetre() {
        initComponents();
        initPerso();
    }

    // reglages ajoutes apres initComponents
    private void initPerso() {
        modeleCriteres = (DefaultTableModel) Tableparamtr.getModel();
        modelePerf = (DefaultTableModel) Tableperform.getModel();
        configurerSaisie(Tableparamtr);
        configurerSaisie(Tableperform);
        installerEditeurSens();

        modeleCriteres.addTableModelListener(e -> {
            if (e.getColumn() == 0 || e.getColumn() == javax.swing.event.TableModelEvent.ALL_COLUMNS) {
                synchroniserEntetes();
            }
        });
    }

    private void largeurResultat(JTable t) {
        if (t.getColumnCount() > 0) {
            t.getColumnModel().getColumn(0).setPreferredWidth(90);
            t.getColumnModel().getColumn(0).setMinWidth(70);
        }
    }

    private void configurerSaisie(JTable t) {
        t.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
    }

    private void installerEditeurSens() {
        Tableparamtr.getColumnModel().getColumn(1).setCellEditor(
                new DefaultCellEditor(new JComboBox<>(new String[]{"MIN", "MAX"})));
    }

    private int premiereLigneVide(DefaultTableModel mod) {
        List<Integer> pleines = lignesNonVides(mod);
        for (int i = 0; i < mod.getRowCount(); i++) {
            if (!pleines.contains(i)) {
                return i;
            }
        }
        return -1;
    }

    private int rangCritere(int ligne) {
        return lignesNonVides(modeleCriteres).indexOf(ligne);
    }

    // nom des criteres en en tete de la matrice
    private void synchroniserEntetes() {
        List<Integer> crit = lignesNonVides(modeleCriteres);
        int n = modelePerf.getColumnCount();
        Object[] noms = new Object[n];
        noms[0] = modelePerf.getColumnName(0);
        for (int c = 1; c < n; c++) {
            String nom = c - 1 < crit.size() ? texte(modeleCriteres.getValueAt(crit.get(c - 1), 0)) : "";
            noms[c] = nom.isEmpty() ? modelePerf.getColumnName(c) : nom;
        }
        boolean change = false;
        for (int c = 0; c < n; c++) {
            if (!String.valueOf(noms[c]).equals(modelePerf.getColumnName(c))) {
                change = true;
            }
        }
        if (change) {
            modelePerf.setColumnIdentifiers(noms);
        }
    }

    // clic droit : ajouter / supprimer
    private void ajouterAlternative() {
        arreterEdition();
        int vide = premiereLigneVide(modelePerf);
        String nom = "A" + (lignesNonVides(modelePerf).size() + 1);
        if (vide >= 0) {
            modelePerf.setValueAt(nom, vide, 0);
        } else {
            Object[] ligne = new Object[modelePerf.getColumnCount()];
            ligne[0] = nom;
            modelePerf.addRow(ligne);
            vide = modelePerf.getRowCount() - 1;
        }
        Tableperform.changeSelection(vide, 1, false, false);
    }

    private void supprimerAlternative() {
        arreterEdition();
        int r = Tableperform.getSelectedRow();
        if (r < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord une alternative (une ligne) dans la matrice de performances.",
                    "Aucune sélection", JOptionPane.INFORMATION_MESSAGE);
        } else if (lignesNonVides(modelePerf).size() <= 2 && lignesNonVides(modelePerf).contains(r)) {
            JOptionPane.showMessageDialog(this, "Il faut au moins 2 alternatives.", "Suppression impossible",
                    JOptionPane.WARNING_MESSAGE);
        } else {
            String nom = texte(modelePerf.getValueAt(r, 0));
            modelePerf.removeRow(r);
        }
    }

    private void ajouterCritere() {
        arreterEdition();
        String nom = JOptionPane.showInputDialog(this, "Nom du nouveau critère :", "C" + (lignesNonVides(modeleCriteres).size() + 1));
        if (nom == null || nom.trim().isEmpty()) {
            return;
        }
        nom = nom.trim();
        int vide = premiereLigneVide(modeleCriteres);

        List<Integer> pleines = lignesNonVides(modeleCriteres);
        if (vide >= 0 && !pleines.isEmpty() && pleines.get(pleines.size() - 1) > vide) {
            vide = -1;
        }
        modelePerf.addColumn(nom);
        if (vide >= 0) {
            modeleCriteres.setValueAt(nom, vide, 0);
            modeleCriteres.setValueAt("MAX", vide, 1);
            modeleCriteres.setValueAt("1", vide, 2);
        } else {
            modeleCriteres.addRow(new Object[]{nom, "MAX", "1", "", ""});
            vide = modeleCriteres.getRowCount() - 1;
        }
        installerEditeurSens();
        synchroniserEntetes();
        Tableparamtr.changeSelection(vide, 1, false, false);
    }

    private void supprimerCritere() {
        arreterEdition();
        int ligne = -1;
        int rang = -1;
        if (Tableparamtr.getSelectedRow() >= 0) {
            ligne = Tableparamtr.getSelectedRow();
            rang = rangCritere(ligne);
        } else if (Tableperform.getSelectedColumn() > 0) {
            rang = Tableperform.convertColumnIndexToModel(Tableperform.getSelectedColumn()) - 1;
            List<Integer> crit = lignesNonVides(modeleCriteres);
            ligne = rang < crit.size() ? crit.get(rang) : -1;
        }
        if (ligne < 0 || rang < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez d'abord un critère : cliquez sur sa ligne dans le tableau "
                    + "des critères (ou sur sa colonne dans la matrice de performances).",
                    "Aucune sélection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (lignesNonVides(modeleCriteres).size() <= 1) {
            JOptionPane.showMessageDialog(this, "Il faut au moins 1 critère.", "Suppression impossible",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String nom = texte(modeleCriteres.getValueAt(ligne, 0));
        if (JOptionPane.showConfirmDialog(this, "Supprimer le critère « " + nom + " » et ses performances ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        int col = rang + 1;
        int m = modelePerf.getRowCount();
        int n = modelePerf.getColumnCount();
        if (col < n) {
            Object[][] data = new Object[m][n - 1];
            Object[] cols = new Object[n - 1];
            for (int c = 0, k = 0; c < n; c++) {
                if (c == col) {
                    continue;
                }
                cols[k] = modelePerf.getColumnName(c);
                for (int i = 0; i < m; i++) {
                    data[i][k] = modelePerf.getValueAt(i, c);
                }
                k++;
            }
            modelePerf.setDataVector(data, cols);
        }
        modeleCriteres.removeRow(ligne);
        Tableparamtr.clearSelection();
        installerEditeurSens();
        synchroniserEntetes();
    }

    // lit et verifie les donnees, lance le calcul, affiche les resultats
    private void lancerAnalyse() {
        try {
            arreterEdition();

            List<Integer> lignesAlt = lignesNonVides(modelePerf);
            List<Integer> lignesCrit = lignesNonVides(modeleCriteres);
            int m = lignesAlt.size();
            int n = modelePerf.getColumnCount() - 1;
            if (m < 2) {
                throw new IllegalArgumentException("Il faut au moins 2 alternatives.");
            }
            if (n < 1) {
                throw new IllegalArgumentException("Il faut au moins 1 critère.");
            }
            if (lignesCrit.size() != n) {
                throw new IllegalArgumentException("La matrice contient " + n + " critère(s) mais le tableau des critères en a "
                        + lignesCrit.size() + ". Il faut une ligne (sens + poids) par critère.");
            }

            String[] noms = new String[m];
            for (int i = 0; i < m; i++) {
                noms[i] = texte(modelePerf.getValueAt(lignesAlt.get(i), 0));
                if (noms[i].isEmpty()) {
                    throw new IllegalArgumentException("L'alternative de la ligne " + (lignesAlt.get(i) + 1) + " n'a pas de nom.");
                }
                for (int k = 0; k < i; k++) {
                    if (noms[k].equalsIgnoreCase(noms[i])) {
                        throw new IllegalArgumentException("Le nom « " + noms[i] + " » est utilisé deux fois.");
                    }
                }
            }

            double[][] perf = new double[m][n];
            for (int i = 0; i < m; i++) {
                for (int j = 0; j < n; j++) {
                    perf[i][j] = lireNombre(modelePerf, lignesAlt.get(i), j + 1,
                            "la performance de " + noms[i] + " sur " + modelePerf.getColumnName(j + 1), Tableperform);
                }
            }

            double[] poids = new double[n];
            boolean[] max = new boolean[n];
            for (int j = 0; j < n; j++) {
                int r = lignesCrit.get(j);
                String nom = texte(modeleCriteres.getValueAt(r, 0));
                String sens = texte(modeleCriteres.getValueAt(r, 1)).toUpperCase(Locale.ROOT);
                if (!sens.equals("MIN") && !sens.equals("MAX")) {
                    selectionner(Tableparamtr, r, 1);
                    throw new IllegalArgumentException("Choisissez le sens (MIN ou MAX) du critère " + nom + ".");
                }
                max[j] = sens.equals("MAX");
                poids[j] = lireNombre(modeleCriteres, r, 2, "le poids du critère " + nom, Tableparamtr);
                if (poids[j] <= 0) {
                    selectionner(Tableparamtr, r, 2);
                    throw new IllegalArgumentException("Le poids du critère " + nom + " doit être strictement positif.");
                }
            }

            double[] bMin = new double[n];
            double[] bMax = new double[n];
            for (int j = 0; j < n; j++) {
                int r = lignesCrit.get(j);
                String nom = texte(modeleCriteres.getValueAt(r, 0));
                bMin[j] = lireBorne(r, 3, "Min du critère " + nom);
                bMax[j] = lireBorne(r, 4, "Max du critère " + nom);
                if (!Double.isNaN(bMin[j]) && !Double.isNaN(bMax[j]) && bMin[j] >= bMax[j]) {
                    selectionner(Tableparamtr, r, 3);
                    throw new IllegalArgumentException("Critère " + nom + " : Min doit être inférieur à Max.");
                }
                for (int i = 0; i < m; i++) {
                    if ((!Double.isNaN(bMin[j]) && perf[i][j] < bMin[j]) || (!Double.isNaN(bMax[j]) && perf[i][j] > bMax[j])) {
                        selectionner(Tableperform, lignesAlt.get(i), j + 1);
                        throw new IllegalArgumentException("La performance de " + noms[i] + " sur " + nom
                                + " sort de l'échelle [Min ; Max] indiquée pour ce critère.");
                    }
                }
            }

            double c = ((Number) Spnconc.getValue()).doubleValue();
            double d = ((Number) Spnrdiscord.getValue()).doubleValue();

            // calcul
            Electre.Resultat r = Electre.analyser(perf, poids, max, bMin, bMax, c, d);
            dernierResultat = r;
            derniersNoms = noms;

            remplirMatrice(Tblmatconcr, noms, r.concordance);
            remplirMatrice(Tblmatdiscord, noms, r.discordance);
            remplirSurclassement(Tblmatsurclass, noms, r.surclassement);
            boolean[][] okC = new boolean[m][m];
            boolean[][] okD = new boolean[m][m];
            for (int a = 0; a < m; a++) {
                for (int b = 0; b < m; b++) {
                    okC[a][b] = r.concordance[a][b] >= c - 1e-9;
                    okD[a][b] = r.discordance[a][b] <= d + 1e-9;
                }
            }
            colorer(Tblmatconcr, okC);
            colorer(Tblmatdiscord, okD);
            colorer(Tblmatsurclass, r.surclassement);
            String[] nomsCrit = new String[n];
            for (int j = 0; j < n; j++) {
                nomsCrit[j] = modelePerf.getColumnName(j + 1);
            }
            remplirNormalisee(noms, nomsCrit, r);

            StringBuilder sb = new StringBuilder();
            for (int idx : r.noyau) {
                sb.append(sb.length() > 0 ? ", " : "").append(noms[idx]);
            }
            if (r.circuit) {
                lblRecommandation.setForeground(new Color(178, 106, 0));
                lblRecommandation.setText("Recommandation : " + sb + "   (attention : circuit dans le graphe, "
                        + "recommandation approximative)");
            } else {
                lblRecommandation.setForeground(new Color(46, 125, 50));
                lblRecommandation.setText("Recommandation : " + sb);
            }
        // erreur de saisie : message, pas de calcul
        } catch (IllegalArgumentException ex) {
            lblRecommandation.setForeground(new Color(198, 40, 40));
            lblRecommandation.setText("Recommandation : —");
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur de saisie", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double lireBorne(int ligne, int col, String description) {
        if (col >= modeleCriteres.getColumnCount() || texte(modeleCriteres.getValueAt(ligne, col)).isEmpty()) {
            return Double.NaN;
        }
        return lireNombre(modeleCriteres, ligne, col, description, Tableparamtr);
    }

    private void remplirNormalisee(String[] noms, String[] crit, Electre.Resultat r) {
        String[] cols = new String[crit.length + 1];
        cols[0] = "Alternative";
        System.arraycopy(crit, 0, cols, 1, crit.length);
        DefaultTableModel mod = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        for (int i = 0; i < noms.length; i++) {
            Object[] ligne = new Object[crit.length + 1];
            ligne[0] = noms[i];
            for (int j = 0; j < crit.length; j++) {
                ligne[j + 1] = String.format(Locale.FRANCE, "%.3f", r.normalisee[i][j]);
            }
            mod.addRow(ligne);
        }
        Object[] w = new Object[crit.length + 1];
        w[0] = "Poids W";
        for (int j = 0; j < crit.length; j++) {
            w[j + 1] = String.format(Locale.FRANCE, "%.3f", r.poidsNormalises[j]);
        }
        mod.addRow(w);
        Tblmatnorm.setModel(mod);
        largeurResultat(Tblmatnorm);
        Lblnorm.setText("MATRICE NORMALISÉE (étape 0, tous les critères à maximiser) — δ = "
                + String.format(Locale.FRANCE, "%.3f", r.delta));
    }

    private List<Integer> lignesNonVides(DefaultTableModel mod) {
        List<Integer> res = new ArrayList<>();
        for (int i = 0; i < mod.getRowCount(); i++) {
            boolean vide = true;
            for (int j = 0; j < mod.getColumnCount() && vide; j++) {
                if (!texte(mod.getValueAt(i, j)).isEmpty()) {
                    vide = false;
                }
            }
            if (!vide) {
                res.add(i);
            }
        }
        return res;
    }

    private void arreterEdition() {
        for (JTable t : new JTable[]{Tableperform, Tableparamtr}) {
            if (t.isEditing()) {
                t.getCellEditor().stopCellEditing();
            }
        }
    }

    private static String texte(Object o) {
        return o == null ? "" : o.toString().trim();
    }

    private static Double nombre(String s) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // erreur si la case est vide ou n est pas un nombre
    private double lireNombre(DefaultTableModel mod, int ligne, int col, String description, JTable table) {
        String s = texte(mod.getValueAt(ligne, col));
        if (s.isEmpty()) {
            selectionner(table, ligne, col);
            throw new IllegalArgumentException("Valeur manquante : " + description + ".");
        }
        Double v = nombre(s);
        if (v == null) {
            selectionner(table, ligne, col);
            throw new IllegalArgumentException("Valeur invalide pour " + description + " : « " + s + " » n'est pas un nombre.");
        }
        return v;
    }

    private void selectionner(JTable t, int ligne, int col) {
        t.changeSelection(ligne, col, false, false);
        t.requestFocusInWindow();
    }

    private DefaultTableModel modeleResultat(String[] noms) {
        String[] cols = new String[noms.length + 1];
        cols[0] = "(A/B)";
        System.arraycopy(noms, 0, cols, 1, noms.length);
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    private void remplirMatrice(JTable table, String[] noms, double[][] v) {
        int m = noms.length;
        DefaultTableModel mod = modeleResultat(noms);
        for (int a = 0; a < m; a++) {
            Object[] ligne = new Object[m + 1];
            ligne[0] = noms[a];
            for (int b = 0; b < m; b++) {
                ligne[b + 1] = (a == b) ? "-" : String.format(Locale.FRANCE, "%.2f", v[a][b]);
            }
            mod.addRow(ligne);
        }
        table.setModel(mod);
        largeurResultat(table);
    }

    private void remplirSurclassement(JTable table, String[] noms, boolean[][] s) {
        int m = noms.length;
        DefaultTableModel mod = modeleResultat(noms);
        for (int a = 0; a < m; a++) {
            Object[] ligne = new Object[m + 1];
            ligne[0] = noms[a];
            for (int b = 0; b < m; b++) {
                ligne[b + 1] = (a == b) ? "-" : (s[a][b] ? "1" : "0");
            }
            mod.addRow(ligne);
        }
        table.setModel(mod);
        largeurResultat(table);
    }

    private void chargerMatriceAleatoire() {
        arreterEdition();
        java.util.Random hasard = new java.util.Random();
        boolean auMoinsUne = false;
        for (int i = 0; i < modelePerf.getRowCount(); i++) {
            if (texte(modelePerf.getValueAt(i, 0)).isEmpty()) {
                continue;
            }
            auMoinsUne = true;
            for (int j = 1; j < modelePerf.getColumnCount(); j++) {
                modelePerf.setValueAt(String.valueOf(1 + hasard.nextInt(20)), i, j);
            }
        }
        if (!auMoinsUne) {
            JOptionPane.showMessageDialog(this, "Donnez d'abord un nom aux alternatives (première colonne de la matrice).",
                    "Aucune alternative", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        for (int i : lignesNonVides(modeleCriteres)) {
            if (texte(modeleCriteres.getValueAt(i, 1)).isEmpty()) {
                modeleCriteres.setValueAt(hasard.nextBoolean() ? "MAX" : "MIN", i, 1);
            }
            if (texte(modeleCriteres.getValueAt(i, 2)).isEmpty()) {
                modeleCriteres.setValueAt(String.valueOf(1 + hasard.nextInt(5)), i, 2);
            }
        }
    }

    // vert si le seuil est respecte, rouge sinon
    private void colorer(JTable table, boolean[][] ok) {
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val, boolean sel, boolean foc, int l, int c) {
                super.getTableCellRendererComponent(t, val, sel, foc, l, c);
                setHorizontalAlignment(c == 0 ? LEFT : CENTER);
                if (!sel) {
                    if (c == 0 || c - 1 == l) {
                        setBackground(Color.WHITE);
                    } else {
                        setBackground(ok[l][c - 1] ? VERT : ROUGE);
                    }
                }
                return this;
            }
        });
        table.repaint();
    }

    private void importerFichier() {
        arreterEdition();
        File f = choisirFichier(true, null);
        if (f != null) {
            lireFichier(f);
        }
    }

    // import csv : CRITERES, SENS, POIDS, SEUILS, MIN, MAX puis les alternatives
    private void lireFichier(File f) {
        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String[] crit = null;
            String[] sens = null;
            String[] poids = null;
            String[] bMin = null;
            String[] bMax = null;
            List<String[]> alts = new ArrayList<>();
            String l;
            while ((l = lecteur.readLine()) != null) {
                l = l.replace("\uFEFF", "").trim();
                if (l.isEmpty()) {
                    continue;
                }
                String[] p = l.split(l.contains(";") ? ";" : ",", -1);
                String cle = p[0].trim().toUpperCase(Locale.ROOT);
                if (cle.equals("CRITERES")) {
                    crit = p;
                } else if (cle.equals("SENS")) {
                    sens = p;
                } else if (cle.equals("POIDS")) {
                    poids = p;
                } else if (cle.equals("MIN")) {
                    bMin = p;
                } else if (cle.equals("MAX")) {
                    bMax = p;
                } else if (cle.equals("SEUILS") && p.length >= 3) {
                    Spnconc.setValue(lireSeuil(p[1]));
                    Spnrdiscord.setValue(lireSeuil(p[2]));
                } else {
                    alts.add(p);
                }
            }
            if (crit == null || crit.length < 2) {
                throw new IllegalArgumentException("la ligne CRITERES est absente ou vide.");
            }
            if (alts.size() < 2) {
                throw new IllegalArgumentException("il faut au moins 2 alternatives.");
            }
            int n = crit.length - 1;
            boolean bornes = bMin != null || bMax != null;
            Object[][] dc = new Object[n + 1][bornes ? 5 : 3];
            Object[] colsPerf = new Object[n + 1];
            colsPerf[0] = modelePerf.getColumnName(0);
            for (int j = 1; j <= n; j++) {
                dc[j - 1][0] = crit[j].trim();
                dc[j - 1][1] = sens != null && j < sens.length ? sens[j].trim().toUpperCase(Locale.ROOT) : "";
                dc[j - 1][2] = poids != null && j < poids.length ? poids[j].trim() : "";
                if (bornes) {
                    dc[j - 1][3] = bMin != null && j < bMin.length ? bMin[j].trim() : "";
                    dc[j - 1][4] = bMax != null && j < bMax.length ? bMax[j].trim() : "";
                }
                colsPerf[j] = crit[j].trim();
            }
            Object[][] dp = new Object[alts.size() + 1][n + 1];
            for (int i = 0; i < alts.size(); i++) {
                String[] p = alts.get(i);
                if (p.length - 1 != n) {
                    throw new IllegalArgumentException("l'alternative « " + p[0].trim() + " » a " + (p.length - 1)
                            + " valeur(s) pour " + n + " critère(s).");
                }
                for (int j = 0; j <= n; j++) {
                    dp[i][j] = p[j].trim();
                }
            }
            Object[] colsCrit = bornes
                    ? new Object[]{modeleCriteres.getColumnName(0), modeleCriteres.getColumnName(1), modeleCriteres.getColumnName(2), "Min", "Max"}
                    : new Object[]{modeleCriteres.getColumnName(0), modeleCriteres.getColumnName(1), modeleCriteres.getColumnName(2)};
            modeleCriteres.setDataVector(dc, colsCrit);
            modelePerf.setDataVector(dp, colsPerf);
            installerEditeurSens();
            dernierResultat = null;
            lblRecommandation.setForeground(new Color(46, 125, 50));
            lblRecommandation.setText("Recommandation : —");
            JOptionPane.showMessageDialog(this, "Fichier « " + f.getName() + " » chargé : " + alts.size()
                    + " alternatives, " + n + " critères.\nCliquez sur LANCER L'ANALYSE.", "Importation", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Impossible de lire le fichier : " + ex.getMessage(), "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, "Fichier incorrect : " + ex.getMessage()
                    + "\nVoir Aide > Format du fichier de données.", "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double lireSeuil(String s) {
        Double v = nombre(s);
        if (v == null || v < 0 || v > 1) {
            throw new IllegalArgumentException("les seuils doivent être des nombres entre 0 et 1.");
        }
        return v;
    }

    private void afficherAide() {
        String html = "<html><body style='width:460px'>"
                + "<h3 style='color:#1f4e79'>Guide d'utilisation</h3>"
                + "<b>1. Données</b> : une ligne par alternative, une colonne par critère. "
                + "Double-clic sur une case pour la modifier. Pour chaque critère, choisir le sens "
                + "(MIN = plus petit c'est mieux, MAX = plus grand c'est mieux) et un poids &gt; 0.<br>"
                + "Clic droit sur un tableau : ajouter ou supprimer une alternative ou un critère.<br>"
                + "Importer un fichier : charger les données depuis un fichier CSV. "
                + "Charger la matrice : remplir les notes au hasard.<br><br>"
                + "<b>2. Seuils</b> : μc (concordance) et μd (discordance), entre 0 et 1. "
                + "a surclasse b si C(a,b) ≥ μc et D(a,b) ≤ μd.<br><br>"
                + "<b>3. Résultat</b> : cliquer sur LANCER L'ANALYSE. En vert : le seuil est respecté, "
                + "en rouge : il ne l'est pas. La recommandation (le noyau) s'affiche sous les matrices. "
                + "Enregistrer les résultats crée un fichier CSV qui s'ouvre avec Excel."
                + "</body></html>";
        JOptionPane.showMessageDialog(this, html, "Guide d'utilisation", JOptionPane.INFORMATION_MESSAGE);
    }

    private void afficherFormat() {
        String html = "<html><body style='width:420px'>"
                + "<h3 style='color:#1f4e79'>Format du fichier de données (.csv)</h3>"
                + "Une information par ligne, valeurs séparées par des point-virgules :<br><br><tt>"
                + "CRITERES;COUT;QUALITE;CONFORT<br>SENS;MIN;MAX;MAX<br>POIDS;3;2;1<br>SEUILS;0,6;0,5<br>"
                + "A1;300;8;6<br>A2;250;7;7<br>A3;400;9;8<br>A4;350;5;5</tt><br><br>"
                + "Les lignes SEUILS, MIN et MAX sont facultatives (MIN et MAX = bornes de l'échelle de chaque critère, "
                + "sinon on prend la plus petite et la plus grande note). Chaque autre ligne est une alternative : "
                + "son nom puis une valeur par critère."
                + "</body></html>";
        JOptionPane.showMessageDialog(this, html, "Format du fichier", JOptionPane.INFORMATION_MESSAGE);
    }

    private File choisirFichier(boolean ouvrir, String nomParDefaut) {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Fichiers CSV / texte (*.csv, *.txt)", "csv", "txt"));
        if (nomParDefaut != null) {
            fc.setSelectedFile(new File(nomParDefaut));
        }
        int rep = ouvrir ? fc.showOpenDialog(this) : fc.showSaveDialog(this);
        if (rep != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File f = fc.getSelectedFile();
        if (!ouvrir && !f.getName().contains(".")) {
            f = new File(f.getParentFile(), f.getName() + ".csv");
        }
        if (!ouvrir && f.exists() && JOptionPane.showConfirmDialog(this, "Le fichier « " + f.getName()
                + " » existe déjà. Le remplacer ?", "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return null;
        }
        return f;
    }

    // export des resultats en csv
    private void enregistrerResultats() {
        if (dernierResultat == null) {
            JOptionPane.showMessageDialog(this, "Lancez d'abord l'analyse.", "Aucun résultat", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        File f = choisirFichier(false, "resultats_electre.csv");
        if (f == null) {
            return;
        }
        String[] noms = derniersNoms;
        Electre.Resultat r = dernierResultat;
        try (PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            w.print('﻿');
            w.println("RESULTATS ELECTRE I");
            w.println("Seuil de concordance;" + String.format(Locale.FRANCE, "%.2f", (Double) Spnconc.getValue()));
            w.println("Seuil de discordance;" + String.format(Locale.FRANCE, "%.2f", (Double) Spnrdiscord.getValue()));
            w.println();
            w.println("MATRICE NORMALISEE (etape 0)");
            StringBuilder en = new StringBuilder("Alternative");
            for (int j = 1; j < modelePerf.getColumnCount(); j++) {
                en.append(';').append(modelePerf.getColumnName(j));
            }
            w.println(en);
            for (int i = 0; i < noms.length; i++) {
                StringBuilder l = new StringBuilder(noms[i]);
                for (double x : r.normalisee[i]) {
                    l.append(';').append(String.format(Locale.FRANCE, "%.3f", x));
                }
                w.println(l);
            }
            StringBuilder wl = new StringBuilder("Poids normalises");
            for (double x : r.poidsNormalises) {
                wl.append(';').append(String.format(Locale.FRANCE, "%.3f", x));
            }
            w.println(wl);
            w.println("delta;" + String.format(Locale.FRANCE, "%.3f", r.delta));
            w.println();
            ecrireMatrice(w, "MATRICE DE CONCORDANCE C(a,b)", noms, r.concordance, null);
            ecrireMatrice(w, "MATRICE DE DISCORDANCE D(a,b)", noms, r.discordance, null);
            ecrireMatrice(w, "SURCLASSEMENT S (1 = la ligne surclasse la colonne)", noms, null, r.surclassement);
            StringBuilder noyau = new StringBuilder("NOYAU (recommandation)");
            for (int idx : r.noyau) {
                noyau.append(';').append(noms[idx]);
            }
            w.println(noyau);
            JOptionPane.showMessageDialog(this, "Résultats enregistrés dans « " + f.getName() + " ».",
                    "Enregistrement", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Impossible d'enregistrer : " + ex.getMessage(), "Erreur",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void ecrireMatrice(PrintWriter w, String titre, String[] noms, double[][] v, boolean[][] s) {
        w.println(titre);
        StringBuilder entete = new StringBuilder("(A/B)");
        for (String nom : noms) {
            entete.append(';').append(nom);
        }
        w.println(entete);
        for (int a = 0; a < noms.length; a++) {
            StringBuilder l = new StringBuilder(noms[a]);
            for (int b = 0; b < noms.length; b++) {
                l.append(';');
                if (a == b) {
                    l.append('-');
                } else if (v != null) {
                    l.append(String.format(Locale.FRANCE, "%.2f", v[a][b]));
                } else {
                    l.append(s[a][b] ? '1' : '0');
                }
            }
            w.println(l);
        }
        w.println();
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        popupMenu = new javax.swing.JPopupMenu();
        pmAjoutAlt = new javax.swing.JMenuItem();
        pmSupprAlt = new javax.swing.JMenuItem();
        sep1 = new javax.swing.JPopupMenu.Separator();
        pmAjoutCrit = new javax.swing.JMenuItem();
        pmSupprCrit = new javax.swing.JMenuItem();
        Lbltitre = new javax.swing.JLabel();
        Pnlresultat = new javax.swing.JPanel();
        btnEnregistrer = new javax.swing.JButton();
        lblRecommandation = new javax.swing.JLabel();
        Lblmatcord = new javax.swing.JLabel();
        jScrollPane4 = new javax.swing.JScrollPane();
        Tblmatconcr = new javax.swing.JTable();
        jScrollPane3 = new javax.swing.JScrollPane();
        Tblmatdiscord = new javax.swing.JTable();
        Lblmatdiscord = new javax.swing.JLabel();
        Lblsurclass = new javax.swing.JLabel();
        Lblresultat = new javax.swing.JLabel();
        jScrollPane5 = new javax.swing.JScrollPane();
        Tblmatsurclass = new javax.swing.JTable();
        Lblnorm = new javax.swing.JLabel();
        jScrollPane6 = new javax.swing.JScrollPane();
        Tblmatnorm = new javax.swing.JTable();
        Pnlseuils = new javax.swing.JPanel();
        Lblseuils = new javax.swing.JLabel();
        Lblconc = new javax.swing.JLabel();
        Lbldisc = new javax.swing.JLabel();
        Spnrdiscord = new javax.swing.JSpinner();
        Spnconc = new javax.swing.JSpinner();
        btnCharger = new javax.swing.JButton();
        btnanalyse = new javax.swing.JButton();
        pnlmatrice = new javax.swing.JPanel();
        lblmat = new javax.swing.JLabel();
        btnImporter = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        Tableperform = new javax.swing.JTable();
        jScrollPane2 = new javax.swing.JScrollPane();
        Tableparamtr = new javax.swing.JTable();
        menuBar = new javax.swing.JMenuBar();
        menuAide = new javax.swing.JMenu();
        miGuide = new javax.swing.JMenuItem();
        miFormat = new javax.swing.JMenuItem();
        miAPropos = new javax.swing.JMenuItem();

        pmAjoutAlt.setText("Ajouter une alternative");
        pmAjoutAlt.addActionListener(this::pmAjoutAltActionPerformed);
        popupMenu.add(pmAjoutAlt);

        pmSupprAlt.setText("Supprimer l'alternative sélectionnée");
        pmSupprAlt.addActionListener(this::pmSupprAltActionPerformed);
        popupMenu.add(pmSupprAlt);
        popupMenu.add(sep1);

        pmAjoutCrit.setText("Ajouter un critère");
        pmAjoutCrit.addActionListener(this::pmAjoutCritActionPerformed);
        popupMenu.add(pmAjoutCrit);

        pmSupprCrit.setText("Supprimer le critère sélectionné");
        pmSupprCrit.addActionListener(this::pmSupprCritActionPerformed);
        popupMenu.add(pmSupprCrit);

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setTitle("ELECTRE I - Aide multicritère à la décision");
        setExtendedState(6);

        Lbltitre.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        Lbltitre.setForeground(new java.awt.Color(31, 78, 121));
        Lbltitre.setText("AIDE MULTICRITÈRE À LA DÉCISION — MÉTHODE ELECTRE I");

        Pnlresultat.setBackground(new java.awt.Color(255, 255, 255));
        Pnlresultat.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(31, 78, 121)));

        btnEnregistrer.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnEnregistrer.setText("Enregistrer les résultats…");
        btnEnregistrer.setToolTipText("Sauvegarde les matrices et la recommandation dans un fichier CSV (ouvrable avec Excel)");
        btnEnregistrer.setFocusPainted(false);
        btnEnregistrer.addActionListener(this::btnEnregistrerActionPerformed);

        lblRecommandation.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRecommandation.setForeground(new java.awt.Color(46, 125, 50));
        lblRecommandation.setText("Recommandation : —");

        Lblmatcord.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lblmatcord.setForeground(new java.awt.Color(60, 72, 88));
        Lblmatcord.setText("MATRICE DE CONCORDANCE C(a,b)");

        Tblmatconcr.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {" A1", null, null, null, null},
                {" A2", null, null, null, null},
                {" A3", null, null, null, null},
                {" A4", null, null, null, null}
            },
            new String [] {
                " (A/B)", " A1", " A2", " A3 ", " A4 "
            }
        ));
        Tblmatconcr.setRowHeight(19);
        Tblmatconcr.setGridColor(new java.awt.Color(220, 226, 234));
        Tblmatconcr.setSelectionBackground(new java.awt.Color(187, 214, 240));
        jScrollPane4.setViewportView(Tblmatconcr);

        Tblmatdiscord.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {" A1", null, null, null, null},
                {" A2", null, null, null, null},
                {" A3", null, null, null, null},
                {" A4", null, null, null, null}
            },
            new String [] {
                " (A/B)  ", " A1", " A2 ", " A3", " A4"
            }
        ));
        Tblmatdiscord.setRowHeight(19);
        Tblmatdiscord.setGridColor(new java.awt.Color(220, 226, 234));
        Tblmatdiscord.setSelectionBackground(new java.awt.Color(187, 214, 240));
        jScrollPane3.setViewportView(Tblmatdiscord);

        Lblmatdiscord.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lblmatdiscord.setForeground(new java.awt.Color(60, 72, 88));
        Lblmatdiscord.setText("MATRICE DE DISCORDANCE D(a,b)");

        Lblsurclass.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lblsurclass.setForeground(new java.awt.Color(60, 72, 88));
        Lblsurclass.setText("SURCLASSEMENT S");

        Lblresultat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        Lblresultat.setForeground(new java.awt.Color(31, 78, 121));
        Lblresultat.setText("3. RÉSULTAT");

        Tblmatsurclass.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {" A1", null, null, null, null},
                {" A2", null, null, null, null},
                {" A3", null, null, null, null},
                {" A4", null, null, null, null}
            },
            new String [] {
                " (A/B) ", " A1", " A2", " A3 ", " A4"
            }
        ));
        Tblmatsurclass.setRowHeight(19);
        Tblmatsurclass.setGridColor(new java.awt.Color(220, 226, 234));
        Tblmatsurclass.setSelectionBackground(new java.awt.Color(187, 214, 240));
        jScrollPane5.setViewportView(Tblmatsurclass);

        Lblnorm.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lblnorm.setForeground(new java.awt.Color(60, 72, 88));
        Lblnorm.setText("MATRICE NORMALISÉE (étape 0)");

        Tblmatnorm.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
            },
            new String [] {
                "Alternative"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        Tblmatnorm.getTableHeader().setReorderingAllowed(false);
        Tblmatnorm.setRowHeight(19);
        Tblmatnorm.setGridColor(new java.awt.Color(220, 226, 234));
        Tblmatnorm.setSelectionBackground(new java.awt.Color(187, 214, 240));
        jScrollPane6.setViewportView(Tblmatnorm);
        if (Tblmatnorm.getColumnModel().getColumnCount() > 0) {
            Tblmatnorm.getColumnModel().getColumn(0).setPreferredWidth(90);
        }

        javax.swing.GroupLayout PnlresultatLayout = new javax.swing.GroupLayout(Pnlresultat);
        Pnlresultat.setLayout(PnlresultatLayout);
        PnlresultatLayout.setHorizontalGroup(
            PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PnlresultatLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Lblresultat, javax.swing.GroupLayout.PREFERRED_SIZE, 104, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
            .addGroup(PnlresultatLayout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PnlresultatLayout.createSequentialGroup()
                        .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 319, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Lblmatcord))
                        .addGap(48, 48, 48)
                        .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 319, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Lblmatdiscord, javax.swing.GroupLayout.PREFERRED_SIZE, 225, javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(44, 44, 44)
                        .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 319, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(Lblsurclass, javax.swing.GroupLayout.PREFERRED_SIZE, 142, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(Lblnorm)
                    .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 1050, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(PnlresultatLayout.createSequentialGroup()
                        .addComponent(lblRecommandation)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnEnregistrer)))
                .addContainerGap(48, Short.MAX_VALUE))
        );
        PnlresultatLayout.setVerticalGroup(
            PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PnlresultatLayout.createSequentialGroup()
                .addGap(7, 7, 7)
                .addComponent(Lblresultat)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Lblnorm)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane6, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(Lblmatcord)
                    .addComponent(Lblmatdiscord)
                    .addComponent(Lblsurclass))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane4, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane5, javax.swing.GroupLayout.PREFERRED_SIZE, 135, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(PnlresultatLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblRecommandation)
                    .addComponent(btnEnregistrer))
                .addContainerGap(307, Short.MAX_VALUE))
        );

        Pnlseuils.setBackground(new java.awt.Color(255, 255, 255));
        Pnlseuils.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(31, 78, 121)));

        Lblseuils.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        Lblseuils.setForeground(new java.awt.Color(31, 78, 121));
        Lblseuils.setText("2. SEUILS");

        Lblconc.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lblconc.setText("Concordance μc");
        Lblconc.setToolTipText("Seuil de concordance : a surclasse b seulement si C(a,b) ≥ μc");

        Lbldisc.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        Lbldisc.setText("Discordance μd");
        Lbldisc.setToolTipText("Seuil de discordance : a surclasse b seulement si D(a,b) ≤ μd");

        Spnrdiscord.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        Spnrdiscord.setModel(new javax.swing.SpinnerNumberModel(0.25d, 0.0d, 1.0d, 0.05d));
        Spnrdiscord.setToolTipText("Seuil de discordance μd (entre 0 et 1)");

        Spnconc.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        Spnconc.setModel(new javax.swing.SpinnerNumberModel(0.8d, 0.0d, 1.0d, 0.05d));
        Spnconc.setToolTipText("Seuil de concordance μc (entre 0 et 1)");

        btnCharger.setBackground(new java.awt.Color(31, 78, 121));
        btnCharger.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnCharger.setForeground(new java.awt.Color(255, 255, 255));
        btnCharger.setText("Charger la matrice");
        btnCharger.setToolTipText("Remplit automatiquement la matrice de performances avec des valeurs aléatoires (modifiables ensuite)");
        btnCharger.setFocusPainted(false);
        btnCharger.addActionListener(this::btnChargerActionPerformed);

        btnanalyse.setBackground(new java.awt.Color(46, 125, 50));
        btnanalyse.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnanalyse.setForeground(new java.awt.Color(255, 255, 255));
        btnanalyse.setText("LANCER L'ANALYSE");
        btnanalyse.setToolTipText("Calculer les matrices et la recommandation");
        btnanalyse.setFocusPainted(false);
        btnanalyse.addActionListener(this::btnanalyseActionPerformed);

        javax.swing.GroupLayout PnlseuilsLayout = new javax.swing.GroupLayout(Pnlseuils);
        Pnlseuils.setLayout(PnlseuilsLayout);
        PnlseuilsLayout.setHorizontalGroup(
            PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PnlseuilsLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, PnlseuilsLayout.createSequentialGroup()
                        .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(PnlseuilsLayout.createSequentialGroup()
                                .addComponent(Lblconc, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(26, 26, 26)
                                .addComponent(Lbldisc, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                            .addGroup(PnlseuilsLayout.createSequentialGroup()
                                .addComponent(Spnconc, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(74, 74, 74)
                                .addComponent(Spnrdiscord, javax.swing.GroupLayout.PREFERRED_SIZE, 82, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(58, 58, 58)))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(btnCharger, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(btnanalyse, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                        .addContainerGap(160, Short.MAX_VALUE))
                    .addGroup(PnlseuilsLayout.createSequentialGroup()
                        .addComponent(Lblseuils, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );
        PnlseuilsLayout.setVerticalGroup(
            PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(PnlseuilsLayout.createSequentialGroup()
                .addGap(18, 18, 18)
                .addComponent(Lblseuils)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(PnlseuilsLayout.createSequentialGroup()
                        .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(Lbldisc)
                            .addComponent(Lblconc))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(PnlseuilsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                            .addComponent(Spnrdiscord)
                            .addComponent(Spnconc))
                        .addGap(94, 94, 94))
                    .addGroup(PnlseuilsLayout.createSequentialGroup()
                        .addComponent(btnCharger)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnanalyse, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
        );

        pnlmatrice.setBackground(new java.awt.Color(255, 255, 255));
        pnlmatrice.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 4, 0, 0, new java.awt.Color(31, 78, 121)));

        lblmat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblmat.setForeground(new java.awt.Color(31, 78, 121));
        lblmat.setText("1. MATRICE DE PERFORMANCES");

        btnImporter.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        btnImporter.setText("Importer un fichier…");
        btnImporter.setToolTipText("Charger les critères, les poids et la matrice depuis un fichier CSV (voir Aide > Format du fichier)");
        btnImporter.setFocusPainted(false);
        btnImporter.addActionListener(this::btnImporterActionPerformed);

        Tableperform.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {" A1", null, null, null},
                {" A2", null, null, null},
                {" A3", null, null, null},
                {" A4", null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Aternative", "Cout", "Qualité", "Confort"
            }
        ));
        Tableperform.setToolTipText("Clic droit : ajouter ou supprimer une alternative ou un critère. Double-clic : modifier une case");
        Tableperform.setComponentPopupMenu(popupMenu);
        Tableperform.setGridColor(new java.awt.Color(220, 226, 234));
        Tableperform.setRowHeight(22);
        Tableperform.setSelectionBackground(new java.awt.Color(187, 214, 240));
        jScrollPane1.setViewportView(Tableperform);

        Tableparamtr.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {" COUT", null, null},
                {" QUALITE", null, null},
                {" CONFORT", null, null},
                {null, null, null}
            },
            new String [] {
                "Critére", "Sens", "Poids"
            }
        ));
        Tableparamtr.setRowHeight(22);
        Tableparamtr.setComponentPopupMenu(popupMenu);
        Tableparamtr.setGridColor(new java.awt.Color(220, 226, 234));
        Tableparamtr.setSelectionBackground(new java.awt.Color(187, 214, 240));
        Tableparamtr.setToolTipText("Clic droit : ajouter ou supprimer un critère. Sens : MIN ou MAX. Poids : nombre > 0");
        jScrollPane2.setViewportView(Tableparamtr);

        javax.swing.GroupLayout pnlmatriceLayout = new javax.swing.GroupLayout(pnlmatrice);
        pnlmatrice.setLayout(pnlmatriceLayout);
        pnlmatriceLayout.setHorizontalGroup(
            pnlmatriceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlmatriceLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlmatriceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addGroup(pnlmatriceLayout.createSequentialGroup()
                        .addComponent(lblmat)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnImporter))
                    .addGroup(pnlmatriceLayout.createSequentialGroup()
                        .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 600, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(53, 53, 53)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 380, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(79, Short.MAX_VALUE))
        );
        pnlmatriceLayout.setVerticalGroup(
            pnlmatriceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlmatriceLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlmatriceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblmat)
                    .addComponent(btnImporter))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlmatriceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        menuAide.setText("Aide");

        miGuide.setAccelerator(javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_F1, 0));
        miGuide.setText("Guide d'utilisation");
        miGuide.addActionListener(this::miGuideActionPerformed);
        menuAide.add(miGuide);

        miFormat.setText("Format du fichier de données");
        miFormat.addActionListener(this::miFormatActionPerformed);
        menuAide.add(miFormat);

        miAPropos.setText("À propos");
        miAPropos.addActionListener(this::miAProposActionPerformed);
        menuAide.add(miAPropos);

        menuBar.add(menuAide);

        setJMenuBar(menuBar);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(86, 86, 86)
                        .addComponent(Lbltitre))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(pnlmatrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(Pnlseuils, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(layout.createSequentialGroup()
                        .addContainerGap()
                        .addComponent(Pnlresultat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(Lbltitre)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlmatrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(Pnlseuils, javax.swing.GroupLayout.PREFERRED_SIZE, 112, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(Pnlresultat, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void pmAjoutAltActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_pmAjoutAltActionPerformed
        ajouterAlternative();
    }//GEN-LAST:event_pmAjoutAltActionPerformed

    private void pmSupprAltActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_pmSupprAltActionPerformed
        supprimerAlternative();
    }//GEN-LAST:event_pmSupprAltActionPerformed

    private void pmAjoutCritActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_pmAjoutCritActionPerformed
        ajouterCritere();
    }//GEN-LAST:event_pmAjoutCritActionPerformed

    private void pmSupprCritActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_pmSupprCritActionPerformed
        supprimerCritere();
    }//GEN-LAST:event_pmSupprCritActionPerformed

    private void btnChargerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChargerActionPerformed
        chargerMatriceAleatoire();
    }//GEN-LAST:event_btnChargerActionPerformed

    private void btnEnregistrerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEnregistrerActionPerformed
        enregistrerResultats();
    }//GEN-LAST:event_btnEnregistrerActionPerformed

    private void btnanalyseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnanalyseActionPerformed
        lancerAnalyse();
    }//GEN-LAST:event_btnanalyseActionPerformed

    private void btnImporterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImporterActionPerformed
        importerFichier();
    }//GEN-LAST:event_btnImporterActionPerformed

    private void miGuideActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miGuideActionPerformed
        afficherAide();
    }//GEN-LAST:event_miGuideActionPerformed

    private void miFormatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miFormatActionPerformed
        afficherFormat();
    }//GEN-LAST:event_miFormatActionPerformed

    private void miAProposActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miAProposActionPerformed
        JOptionPane.showMessageDialog(this, "ELECTRE I - aide multicritère à la décision\n"
                + "Module Systèmes d'Aide à la Décision, L3 ISIL\n\n"
                + "Réalisé par OUDINAT Ines et KAID Bouchra Sara, groupe 7", "À propos", JOptionPane.INFORMATION_MESSAGE);
    }//GEN-LAST:event_miAProposActionPerformed

    public static void main(String args[]) {
        java.awt.EventQueue.invokeLater(() -> new Fenetre().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel Lblconc;
    private javax.swing.JLabel Lbldisc;
    private javax.swing.JLabel Lblmatcord;
    private javax.swing.JLabel Lblmatdiscord;
    private javax.swing.JLabel Lblnorm;
    private javax.swing.JLabel Lblresultat;
    private javax.swing.JLabel Lblseuils;
    private javax.swing.JLabel Lblsurclass;
    private javax.swing.JLabel Lbltitre;
    private javax.swing.JPanel Pnlresultat;
    private javax.swing.JPanel Pnlseuils;
    private javax.swing.JSpinner Spnconc;
    private javax.swing.JSpinner Spnrdiscord;
    private javax.swing.JTable Tableparamtr;
    private javax.swing.JTable Tableperform;
    private javax.swing.JTable Tblmatconcr;
    private javax.swing.JTable Tblmatdiscord;
    private javax.swing.JTable Tblmatnorm;
    private javax.swing.JTable Tblmatsurclass;
    private javax.swing.JButton btnCharger;
    private javax.swing.JButton btnEnregistrer;
    private javax.swing.JButton btnImporter;
    private javax.swing.JButton btnanalyse;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JScrollPane jScrollPane4;
    private javax.swing.JScrollPane jScrollPane5;
    private javax.swing.JScrollPane jScrollPane6;
    private javax.swing.JLabel lblRecommandation;
    private javax.swing.JLabel lblmat;
    private javax.swing.JMenu menuAide;
    private javax.swing.JMenuBar menuBar;
    private javax.swing.JMenuItem miAPropos;
    private javax.swing.JMenuItem miFormat;
    private javax.swing.JMenuItem miGuide;
    private javax.swing.JMenuItem pmAjoutAlt;
    private javax.swing.JMenuItem pmAjoutCrit;
    private javax.swing.JMenuItem pmSupprAlt;
    private javax.swing.JMenuItem pmSupprCrit;
    private javax.swing.JPanel pnlmatrice;
    private javax.swing.JPopupMenu popupMenu;
    private javax.swing.JPopupMenu.Separator sep1;
    // End of variables declaration//GEN-END:variables
}
