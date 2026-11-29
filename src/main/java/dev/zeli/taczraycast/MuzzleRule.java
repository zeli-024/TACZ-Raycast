package dev.zeli.taczraycast;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.modifier.JsonProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * How much of a shot's tracer and muzzle flash shows, from the gun's muzzle attachment as the gun pack declares it:
 * a suppressor hides them, a flash hider halves them. Reads the same data on server and client, built-in muzzles included.
 */
public final class MuzzleRule {
    /** A flash hider without a suppressor halves the tracer and flash. */
    private static final float FLASH_HIDER = 0.5F;

    private MuzzleRule() {
    }

    /** 0 hides, 1 is fully visible. */
    public static float opacity(ItemStack gun) {
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) {
            return 1;
        }
        ResourceLocation muzzle = iGun.getAttachmentId(gun, AttachmentType.MUZZLE);
        if (DefaultAssets.isEmptyAttachmentId(muzzle)) {
            ItemStack builtin = iGun.getBuiltinAttachment(gun, AttachmentType.MUZZLE);
            IAttachment attachment = IAttachment.getIAttachmentOrNull(builtin);
            if (attachment == null) {
                return 1;
            }
            muzzle = attachment.getAttachmentId(builtin);
        }
        ResourceLocation id = muzzle;
        AttachmentData data = TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
                .map(index -> index.getGunData().getExclusiveAttachments().get(id))
                .orElseGet(() -> TimelessAPI.getCommonAttachmentIndex(id).map(index -> index.getData()).orElse(null));
        if (data == null) {
            return 1;
        }
        if (silenced(data)) {
            return 0;
        }
        return data.hasFlashHider() ? FLASH_HIDER : 1;
    }

    private static boolean silenced(AttachmentData data) {
        JsonProperty<?> silence = data.getModifier().get(SilenceModifier.ID);
        return silence != null && silence.getValue() instanceof Pair<?, ?> pair && pair.right() instanceof Boolean on && on;
    }
}
