package enhanced.harpy.medico;

/**
 * Duck type added to Harpy's LobbyHostPayload by LobbyHostPayloadMedicoMixin.
 * Carries the host's Medico count at the end of the payload stream without
 * changing Harpy's Settings record.
 */
public interface MedicoPayloadCount {
    int getMedicoCount();

    void setMedicoCount(int medicoCount);

    int getAlertadorCount();

    void setAlertadorCount(int alertadorCount);

    int getIngenieroCount();

    void setIngenieroCount(int ingenieroCount);

    int getLocalizadorCount();

    void setLocalizadorCount(int localizadorCount);
}
