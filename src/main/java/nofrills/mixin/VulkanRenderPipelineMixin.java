package nofrills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.api.BackendRenderPipeline;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPipeline;
import nofrills.events.WorldRenderEvent;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanRenderPipeline.class)
public class VulkanRenderPipelineMixin {

    @WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkPipelineRasterizationStateCreateInfo;lineWidth(F)Lorg/lwjgl/vulkan/VkPipelineRasterizationStateCreateInfo;"))
    private static VkPipelineRasterizationStateCreateInfo onSetLineWidth(VkPipelineRasterizationStateCreateInfo instance, float value, Operation<VkPipelineRasterizationStateCreateInfo> original, @Local(argsOnly = true, name = "pipelineCreateInfo") BackendRenderPipeline.CreateInfo pipelineCreateInfo) {
        if (pipelineCreateInfo.name().equals(WorldRenderEvent.TRACER_PIPELINE.getLocation().toString())) {
            return original.call(instance, 4.0f);
        }
        return original.call(instance, value);
    }
}
