package nofrills.features.misc;

import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import nofrills.config.Feature;
import nofrills.events.EntityRenderEvent;
import nofrills.events.EventListener;
import nofrills.misc.Utils;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@EventListener
public class NoTreeAnimation {
    public static final Feature instance = new Feature("noTreeAnimation");

    private static final List<SoundType> soundTypes = List.of(
            SoundType.WOOD,
            SoundType.CHERRY_WOOD,
            SoundType.BAMBOO_WOOD,
            SoundType.NETHER_WOOD
    );
    private static final HashSet<Block> blocks = (HashSet<Block>) BuiltInRegistries.BLOCK.stream()
            .filter(b -> b instanceof LeavesBlock || (b instanceof RotatedPillarBlock && soundTypes.contains(b.defaultBlockState().getSoundType())))
            .collect(Collectors.toSet());


    @EventHandler
    private static void onEntityRender(EntityRenderEvent event) {
        if (instance.isActive() && event.entity instanceof Display.BlockDisplay display && blocks.contains(display.getBlockState().getBlock())) {
            if (Utils.isInGalatea() || Utils.isInHub() || Utils.isInArea("The Park")) {
                event.cancel();
            }
        }
    }
}
