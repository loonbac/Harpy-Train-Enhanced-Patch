package enhanced.harpy.medico;

/**
 * Duck type added to Wathe's GameWorldComponent by
 * GameWorldComponentMedicoMixin. Holds how many Medicos the host configured
 * for the next round (0 = disabled), like the killer/vigilante counts.
 */
public interface EnhancedGameWorld {
    int getMedicoCount();

    void setMedicoCount(int medicoCount);

    int getAlertadorCount();

    void setAlertadorCount(int alertadorCount);

    int getIngenieroCount();

    void setIngenieroCount(int ingenieroCount);

    int getLocalizadorCount();

    void setLocalizadorCount(int localizadorCount);
}
