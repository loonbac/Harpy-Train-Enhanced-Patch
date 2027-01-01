package enhanced.harpy.localizador;

import net.fabricmc.fabric.api.item.v1.FabricItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.UseAction;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/**
 * The Localizador's train map. Held in the main hand it renders as a
 * first-person tablet (see HeldTrainMap); holding right-click raises it
 * into consult pose as a continuous UseAction.NONE use: consume results
 * and a generous max use time keep isUsingItem() true while held with
 * no hand swing and no re-trigger every 4 ticks.
 */
public class TrainMapItem extends Item implements FabricItem {
    public static final TrainMapItem ITEM = new TrainMapItem();

    public TrainMapItem() {
        super(new Item.Settings().maxCount(1));
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.NONE;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) {
            return ActionResult.PASS;
        }
        player.setCurrentHand(context.getHand());
        return ActionResult.CONSUME;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand,
                                                  ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    public static ItemStack stack() {
        return new ItemStack(ITEM);
    }
}
