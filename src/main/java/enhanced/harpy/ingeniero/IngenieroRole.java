package enhanced.harpy.ingeniero;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.client.gui.RoleAnnouncementTexts;
import dev.doctor4t.wathe.game.GameConstants;

/**
 * The Ingeniero role: a passenger-aligned role whose only effect is access to
 * the vents (alcantarillas). Registration mirrors MedicoRole and AlertadorRole;
 * canUseKiller stays false so it gains none of the killer features.
 */
public final class IngenieroRole {
    public static final int COLOR = 0xE67E22;

    public static final Role INGENIERO = WatheRoles.registerRole(
            new Role(Wathe.id("ingeniero"), COLOR, true, false,
                    Role.MoodType.REAL, GameConstants.getInTicks(0, 10), false));

    public static final RoleAnnouncementTexts.RoleAnnouncementText TEXT =
            RoleAnnouncementTexts.registerRoleAnnouncementText(
                    new RoleAnnouncementTexts.RoleAnnouncementText("ingeniero", COLOR));

    private IngenieroRole() {
    }

    /** Forces class initialization (and therefore registration) once. */
    public static void touch() {
        // INGENIERO and TEXT are registered by the static initializer.
    }
}
