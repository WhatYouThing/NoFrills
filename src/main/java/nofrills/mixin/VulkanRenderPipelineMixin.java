package nofrills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vulkan.VulkanRenderPipeline;
import nofrills.events.WorldRenderEvent;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanRenderPipeline.class)
public class VulkanRenderPipelineMixin {

    @WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VkPipelineRasterizationStateCreateInfo;lineWidth(F)Lorg/lwjgl/vulkan/VkPipelineRasterizationStateCreateInfo;"))
    private static VkPipelineRasterizationStateCreateInfo onSetLineWidth(VkPipelineRasterizationStateCreateInfo instance, float value, Operation<VkPipelineRasterizationStateCreateInfo> original, @Local(argsOnly = true, name = "pipeline") RenderPipeline pipeline) {
        if (pipeline == WorldRenderEvent.TRACER_PIPELINE) {
            return original.call(instance, 4.0f);
        }
        return original.call(instance, value);
    }
}
