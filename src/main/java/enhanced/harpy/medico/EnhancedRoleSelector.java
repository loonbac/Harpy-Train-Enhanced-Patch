package enhanced.harpy.medico;

import java.util.List;
import java.util.UUID;

/**
 * Duck type added to Wathe's ScoreboardRoleSelectorComponent by
 * ScoreboardRoleSelectorMedicoMixin. Holds the players reserved for the
 * Medico role by the forceRole command, mirroring the killer/vigilante lists.
 */
public interface EnhancedRoleSelector {
    List<UUID> getForcedMedicos();

    List<UUID> getForcedAlertadores();

    List<UUID> getForcedIngenieros();

    List<UUID> getForcedLocalizadores();
}
