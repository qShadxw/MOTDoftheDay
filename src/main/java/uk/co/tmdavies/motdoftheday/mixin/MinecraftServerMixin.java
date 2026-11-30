package uk.co.tmdavies.motdoftheday.mixin;

import net.minecraft.network.protocol.status.ServerStatus;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import uk.co.tmdavies.motdoftheday.MOTDoftheDay;
import uk.co.tmdavies.motdoftheday.util.MotdFormatter;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {

    @Shadow
    private String motd;

    /**
     * Vanilla builds the status description with Component.nullToEmpty(motd), a plain literal,
     * which cannot carry hex colours. Swap it for a properly styled component while the mod is
     * managing the MOTD.
     */
    @Inject(method = "buildServerStatus", at = @At("RETURN"), cancellable = true)
    private void motdoftheday$formatMotd(CallbackInfoReturnable<ServerStatus> cir) {
        if (MOTDoftheDay.getMotd() == null) {
            return;
        }

        ServerStatus original = cir.getReturnValue();

        cir.setReturnValue(new ServerStatus(
                MotdFormatter.parse(this.motd),
                original.players(),
                original.version(),
                original.favicon(),
                original.enforcesSecureChat()
        ));
    }

}
