package SAD.algo;

import java.util.ArrayList;
import java.util.List;

// calcul de la methode electre i
public class Electre {
    // marge pour les erreurs d arrondi
    private static final double EPS = 1e-9;

    // regroupe tous les resultats du calcul
    public static class Resultat {
        public final double[][] normalisee;
        public final double[] poidsNormalises;
        public final double delta;
        public final double[][] concordance;
        public final double[][] discordance;
        public final boolean[][] surclassement;
        public final List<Integer> noyau;
        public final boolean circuit;

        Resultat(double[][] n, double[] w, double delta, double[][] c, double[][] d, boolean[][] s,
                 List<Integer> noyau, boolean circuit) {
            this.normalisee = n;
            this.poidsNormalises = w;
            this.delta = delta;
            this.concordance = c;
            this.discordance = d;
            this.surclassement = s;
            this.noyau = noyau;
            this.circuit = circuit;
        }
    }

    public static Resultat analyser(double[][] perf, double[] poids, boolean[] max,
                                    double[] bMin, double[] bMax, double c, double d) {
        int m = perf.length;
        int n = poids.length;

        // etape 0 : poids normalises et matrice normalisee (entre 0 et 1)
        double somme = 0;
        for (double w : poids) {
            somme += w;
        }
        double[] W = new double[n];
        for (int j = 0; j < n; j++) {
            W[j] = poids[j] / somme;
        }

        double[][] G = new double[m][n];
        for (int j = 0; j < n; j++) {
            double mn = Double.POSITIVE_INFINITY;
            double mx = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < m; i++) {
                mn = Math.min(mn, perf[i][j]);
                mx = Math.max(mx, perf[i][j]);
            }
            if (bMin != null && !Double.isNaN(bMin[j])) {
                mn = bMin[j];
            }
            if (bMax != null && !Double.isNaN(bMax[j])) {
                mx = bMax[j];
            }
            double etendue = mx - mn;
            for (int i = 0; i < m; i++) {
                if (etendue <= EPS) {
                    G[i][j] = 1.0;
                } else if (max[j]) {
                    G[i][j] = (perf[i][j] - mn) / etendue;
                } else {
                    G[i][j] = (mx - perf[i][j]) / etendue;
                }
            }
        }

        // delta = plus grand ecart sur un meme critere, sert a la discordance
        double delta = 0;
        for (int j = 0; j < n; j++) {
            double mn = Double.POSITIVE_INFINITY;
            double mx = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < m; i++) {
                mn = Math.min(mn, G[i][j]);
                mx = Math.max(mx, G[i][j]);
            }
            delta = Math.max(delta, mx - mn);
        }

        double[][] C = new double[m][m];
        double[][] D = new double[m][m];
        boolean[][] S = new boolean[m][m];
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                if (a == b) {
                    continue;
                }
                // etapes 1, 2, 3 : concordance, discordance, surclassement
                double conc = 0;
                double ecart = 0;
                for (int j = 0; j < n; j++) {
                    if (G[a][j] >= G[b][j] - EPS) {
                        conc += W[j];
                    } else {
                        ecart = Math.max(ecart, G[b][j] - G[a][j]);
                    }
                }
                C[a][b] = Math.min(1.0, conc);
                D[a][b] = delta <= EPS ? 0 : ecart / delta;
                S[a][b] = C[a][b] >= c - EPS && D[a][b] <= d + EPS;
            }
        }

        // etape 4 : noyau = non surclassees, on retire celles qu elles surclassent, on recommence
        List<Integer> noyau = new ArrayList<>();
        boolean[] retiree = new boolean[m];
        boolean change = true;
        while (change) {
            change = false;
            for (int x = 0; x < m; x++) {
                if (retiree[x]) {
                    continue;
                }
                boolean surclassee = false;
                for (int a = 0; a < m; a++) {
                    if (!retiree[a] && S[a][x]) {
                        surclassee = true;
                    }
                }
                if (!surclassee) {
                    noyau.add(x);
                    retiree[x] = true;
                    for (int y = 0; y < m; y++) {
                        if (S[x][y]) {
                            retiree[y] = true;
                        }
                    }
                    change = true;
                }
            }
        }

        // circuit si a s b et b s a, ou alternatives restantes
        boolean circuit = false;
        for (int a = 0; a < m; a++) {
            for (int b = 0; b < m; b++) {
                if (S[a][b] && S[b][a]) {
                    circuit = true;
                }
            }
        }
        for (int x = 0; x < m; x++) {
            if (!retiree[x]) {
                circuit = true;
                noyau.add(x);
            }
        }
        return new Resultat(G, W, delta, C, D, S, noyau, circuit);
    }
}
