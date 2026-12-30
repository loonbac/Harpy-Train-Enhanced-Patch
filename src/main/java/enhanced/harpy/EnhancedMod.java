package enhanced.harpy;

import enhanced.harpy.alertador.AlertadorRole;
import enhanced.harpy.ingeniero.IngenieroRole;
import enhanced.harpy.medico.MedicoRole;
import net.fabricmc.api.ModInitializer;

public class EnhancedMod implements ModInitializer {
    @Override
    public void onInitialize() {
        // Referencing the class runs its static initializer, which registers
        // the Medico role and its announcement text with Wathe.
        MedicoRole.touch();
        // Same for the Alertador role and its announcement text.
        AlertadorRole.touch();
        // Same for the Ingeniero role and its announcement text.
        IngenieroRole.touch();
    }
}
