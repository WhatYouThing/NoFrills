package nofrills.events;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.gizmos.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nofrills.misc.RenderColor;
import nofrills.misc.RenderStyle;
import org.joml.Vector3f;

import static net.minecraft.client.renderer.RenderPipelines.LINES_SNIPPET;
import static net.minecraft.util.LightCoordsUtil.FULL_BRIGHT;
import static nofrills.Main.mc;

public class WorldRenderEvent {
    public static final RenderPipeline TRACER_PIPELINE = RenderPipelines.register(RenderPipeline.builder(LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("nofrills", "pipeline/tracer"))
            .withPrimitiveTopology(PrimitiveTopology.DEBUG_LINE_STRIP)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, true))
            .build()
    );
    public static final RenderType TRACER_RENDER_TYPE = RenderType.create("nofrills_tracer",
            RenderSetup.builder(TRACER_PIPELINE).createRenderSetup()
    );
    public static final boolean IS_VULKAN = mc.options.preferredGraphicsBackend().get().equals(PreferredGraphicsApi.VULKAN);

    public final DeltaTracker tickCounter = mc.getDeltaTracker();
    public final SimpleGizmoCollector gizmos;
    public final CameraRenderState camera;
    public final PoseStack matrices;
    public final LevelRenderState state;
    public final SubmitNodeStorage storage;

    public WorldRenderEvent(LevelRenderState state, PoseStack matrices, SubmitNodeStorage storage, SimpleGizmoCollector gizmos) {
        this.camera = state.cameraRenderState;
        this.matrices = matrices;
        this.state = state;
        this.storage = storage;
        this.gizmos = gizmos;
    }

    public void drawFilled(AABB box, boolean throughWalls, RenderColor color) {
        this.pushGizmo(new CuboidGizmo(box, GizmoStyle.fill(color.argb()), false), throughWalls);
    }

    public void drawOutline(AABB box, boolean throughWalls, RenderColor color) {
        this.pushGizmo(new CuboidGizmo(box, GizmoStyle.stroke(color.argb()), false), throughWalls);
    }

    public void drawCircle(Vec3 point, double radius, boolean throughWalls, RenderColor color) {
        this.pushGizmo(new CircleGizmo(point, (float) radius, GizmoStyle.stroke(color.argb())), throughWalls);
    }

    public void drawStyled(AABB box, RenderStyle style, boolean throughWalls, RenderColor outlineColor, RenderColor filledColor) {
        if (!style.equals(RenderStyle.Outline)) {
            this.drawFilled(box, throughWalls, filledColor);
        }
        if (!style.equals(RenderStyle.Filled)) {
            this.drawOutline(box, throughWalls, outlineColor);
        }
    }

    public void drawText(Vec3 pos, Component text, float scale, boolean throughWalls, RenderColor color) {
        PoseStack matrices = new PoseStack();
        Vec3 camPos = this.camera.pos;
        float textX = (float) (pos.x() - camPos.x());
        float textY = (float) (pos.y() - camPos.y());
        float textZ = (float) (pos.z() - camPos.z());
        matrices.translate(textX, textY, textZ);
        matrices.rotateAround(camera.orientation, 0.0f, 0.0f, 0.0f);
        matrices.scale(scale, -scale, scale);
        this.storage.submitText(matrices, -mc.font.width(text) / 2f, 1.0f, text.getVisualOrderText(), true, throughWalls ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL, FULL_BRIGHT, color.argb(), 0, 0);
    }

    public void drawDistanceScaledText(Vec3 pos, Component text, float baseScale, float scaling, boolean throughWalls, RenderColor color) {
        double dist = this.camera.pos.distanceTo(pos);
        float distScale = (float) (1 + dist * scaling);
        float scale = Math.max(baseScale * distScale, baseScale);
        this.drawText(pos.add(0.0, dist * baseScale, 0.0), text, scale, throughWalls, color);
    }

    public void drawDistanceScaledText(Vec3 pos, Component text, float baseScale, boolean throughWalls, RenderColor color) {
        this.drawDistanceScaledText(pos, text, baseScale, 0.1f, throughWalls, color);
    }

    public void drawBeam(Vec3 pos, int height, boolean throughWalls, RenderColor color) {
        this.drawFilled(AABB.ofSize(pos, 0.5, 0, 0.5).expandTowards(0, height, 0), throughWalls, color);
    }

    public void drawFilledWithBeam(AABB box, int height, boolean throughWalls, RenderColor color) {
        Vec3 center = box.getCenter();
        this.drawFilled(box, throughWalls, color);
        this.drawBeam(center.add(0, box.maxY - center.y(), 0), height, throughWalls, color);
    }

    public void drawLine(Vec3 from, Vec3 to, double width, boolean throughWalls, RenderColor color) {
        this.pushGizmo(new LineGizmo(from, to, color.argb(), (float) width), throughWalls);
    }

    public void drawTracer(Vec3 pos, RenderColor color) {
        Vec3 point = this.camera.pos.add(Vec3.directionFromRotation(this.camera.xRot, this.camera.yRot));
        if (IS_VULKAN) {
            this.storage.submitCustomGeometry(this.matrices, TRACER_RENDER_TYPE, (pose, consumer) -> {
                pose.translate((float) -this.camera.pos.x, (float) -this.camera.pos.y, (float) -this.camera.pos.z);
                Vector3f normal = pos.toVector3f().sub((float) point.x, (float) point.y, (float) point.z).normalize(new Vector3f(1.0f, 1.0f, 1.0f));
                consumer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                        .setNormal(pose, normal)
                        .setColor(color.argb())
                        .setLineWidth(1.0f)
                        .setUv(1.0f, 1.0f);
                consumer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z)
                        .setNormal(pose, normal)
                        .setColor(color.argb())
                        .setLineWidth(1.0f)
                        .setUv(1.0f, 1.0f);
            });
        } else {
            this.drawLine(point, pos, 4.0f, true, color);
        }
    }

    public float delta() {
        return this.tickCounter.getGameTimeDeltaPartialTick(true);
    }

    public void pushGizmo(Gizmo gizmo, boolean throughWalls) {
        if (throughWalls) {
            this.gizmos.add(gizmo).setAlwaysOnTop();
        } else {
            this.gizmos.add(gizmo);
        }
    }
}
