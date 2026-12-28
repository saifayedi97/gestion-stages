package tn.iit.stages.model;

/** Nature d'un retour de l'encadrant. */
public enum TypeObservation {
    OBSERVATION("Observation"),
    RECOMMANDATION("Recommandation");

    private final String libelle;

    TypeObservation(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les pages. */
    public String getLibelle() {
        return libelle;
    }
}
