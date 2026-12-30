package enhanced.harpy.medico;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameConstants;

/**
 * The Medico role: a passenger-aligned role whose only effect is that the
 * vitals tablet cannot be bought by anyone and each Medico starts the round
 * holding one. Registration mirrors HarpyRoles.SHAPESHIFTER.
 */
public final class MedicoRole {
    public static final int COLOR = 0x3DD68C;

    public static final Role MEDICO = WatheRoles.registerRole(
            new Role(Wathe.id("medico"), COLOR, true, false,
                    Role.MoodType.REAL, GameConstants.getInTicks(0, 10), false));

    public static final RoleAnnouncementTexts.RoleAnnouncementText TEXT =
            RoleAnnouncementTexts.registerRoleAnnouncementText(
                    new RoleAnnouncementTexts.RoleAnnouncementText("medico", COLOR));

    private MedicoRole() {
    }

    /** Forces class initialization (and therefore registration) once. */
    public static void touch() {
        // MEDICO and TEXT are registered by the static initializer.
    }
}
