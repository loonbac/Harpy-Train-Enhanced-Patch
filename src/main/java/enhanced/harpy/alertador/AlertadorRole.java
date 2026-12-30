package enhanced.harpy.alertador;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameConstants;

/**
 * The Alertador role: a passenger-aligned role that starts the round holding
 * a phone and, when killed, sends a phone message to every player holding a
 * phone at that moment. Registration mirrors MedicoRole.
 */
public final class AlertadorRole {
    public static final int COLOR = 0xFF9F1C;

    public static final Role ALERTADOR = WatheRoles.registerRole(
            new Role(Wathe.id("alertador"), COLOR, true, false,
                    Role.MoodType.REAL, GameConstants.getInTicks(0, 10), false));

    public static final RoleAnnouncementTexts.RoleAnnouncementText TEXT =
            RoleAnnouncementTexts.registerRoleAnnouncementText(
                    new RoleAnnouncementTexts.RoleAnnouncementText("alertador", COLOR));

    private AlertadorRole() {
    }

    /** Forces class initialization (and therefore registration) once. */
    public static void touch() {
        // ALERTADOR and TEXT are registered by the static initializer.
    }
}
