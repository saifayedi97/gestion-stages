package tn.iit.stages.model;

/** État d'une étape de progression. */
public enum StatutEtape {
    A_FAIRE("À faire"),
    VALIDEE("Validée");

    private final String libelle;

    StatutEtape(String libelle) {
        this.libelle = libelle;
    }

    /** Texte affiché dans les pages. */
    public String getLibelle() {
        return libelle;
    }
}
