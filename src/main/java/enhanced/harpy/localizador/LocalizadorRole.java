package enhanced.harpy.localizador;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameConstants;

/**
 * The Localizador role: a passenger-aligned role whose only effect is access to
 * the vents (alcantarillas). Registration mirrors MedicoRole and AlertadorRole;
 * canUseKiller stays false so it gains none of the killer features.
 */
public final class LocalizadorRole {
    public static final int COLOR = 0x3498DB;

    public static final Role LOCALIZADOR = WatheRoles.registerRole(
            new Role(Wathe.id("localizador"), COLOR, true, false,
                    Role.MoodType.REAL, GameConstants.getInTicks(0, 10), false));

    public static final RoleAnnouncementTexts.RoleAnnouncementText TEXT =
            RoleAnnouncementTexts.registerRoleAnnouncementText(
                    new RoleAnnouncementTexts.RoleAnnouncementText("localizador", COLOR));

    private LocalizadorRole() {
    }

    /** Forces class initialization (and therefore registration) once. */
    public static void touch() {
        // LOCALIZADOR and TEXT are registered by the static initializer.
    }
}
