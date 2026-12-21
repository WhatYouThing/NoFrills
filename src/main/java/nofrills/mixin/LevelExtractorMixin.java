package nofrills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import nofrills.events.EntityRenderEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import static nofrills.Main.eventBus;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {

    @WrapOperation(method = "extractVisibleEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;isEntityVisible(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDDFJ)Z"))
    private boolean onBeforeRenderEntity(LevelExtractor instance, Entity entity, Frustum frustum, double camX, double camY, double camZ, float partialTicks, long chunkFadeDuration, Operation<Boolean> original) {
        if (eventBus.post(new EntityRenderEvent(entity)).isCancelled()) {
            return false;
        }
        return original.call(instance, entity, frustum, camX, camY, camZ, partialTicks, chunkFadeDuration);
    }
}
