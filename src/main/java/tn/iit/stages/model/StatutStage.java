package tn.iit.stages.model;

/** Cycle de vie d'un stage : PLANIFIE, puis EN_COURS, puis TERMINE. ANNULE est possible avant la fin. */
public enum StatutStage {
    PLANIFIE("Planifié"),
    EN_COURS("En cours"),
    TERMINE("Terminé"),
    ANNULE("Annulé");

    private final String libelle;

    StatutStage(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les pages. */
    public String getLibelle() {
        return libelle;
    }
}
