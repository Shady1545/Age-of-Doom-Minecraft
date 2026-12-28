package io.github.shady1545.ageofdoom.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.shady1545.ageofdoom.visuals.DoomEffect;
import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

public final class DoomRenderer {
    private static final Map<UUID, DoomEffect> active = new LinkedHashMap<>();
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("minecraft","textures/block/white_concrete.png");
    private static ClientLevel world;
    private DoomRenderer() {}

    private static void level(ClientLevel next) {
        if (world != next) {
            active.clear();
            world = next;
        }
    }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(DoomEffect.TYPE, (fx, context) -> {
            level(context.client().level);
            if (fx.kind() == DoomEffect.Kind.STOP) active.remove(fx.id());
            else active.put(fx.id(), fx);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> level(null));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            level(client.level);
            if (world != null) active.values().removeIf(f -> world.getGameTime() >= f.start() + f.ticks());
        });
        LevelRenderEvents.COLLECT_SUBMITS.register(DoomRenderer::collect);
    }

    private static void collect(LevelRenderContext context) {
        if (world == null || world != Minecraft.getInstance().level || active.isEmpty()) return;
        var camera = context.levelState().cameraRenderState;
        float partial = camera.cameraEntityPartialTicks;
        for (var fx : active.values()) {
            double age = world.getGameTime() - fx.start() + partial;
            if (age < 0 || age >= fx.ticks()) continue;
            Vec3 center = fx.at(age);
            if (fx.kind() == DoomEffect.Kind.SOUL) {
                var target = world.getEntity(fx.targetId());
                if (target == null) continue;
                center = target.getPosition(partial).add(0, target.getBbHeight() * .55, 0);
            }
            Vec3 delta = center.subtract(camera.pos);
            if (delta.lengthSqr() > 96 * 96) continue;
            int segments = delta.lengthSqr() > 24 * 24 ? 12 : 32;
            var pose = context.poseStack();
            pose.pushPose();
            pose.translate(delta.x, delta.y, delta.z);
            float size = fx.scale();
            pose.scale(size, size, size);
            context.submitNodeCollector().submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(WHITE),
                (p, buf) -> new Geometry(p, buf, segments).draw(fx, age));
            pose.popPose();
        }
    }

    // Immutable inputs only: deferred geometry never reads the live client world.
    private record Geometry(PoseStack.Pose pose, VertexConsumer out, int segments) {
        private void point(double x, double y, double z, int rgba) {
            out.addVertex(pose,(float)x,(float)y,(float)z).setColor(rgba).setUv(.5f,.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(pose,0,1,0);
        }

        private void band(double r, double y, int inner, double outer, double top, int edge) {
            for (int i = 0; i < segments; i++) {
                double a = TAU*i/segments, b = TAU*(i+1)/segments;
                point(cos(a)*r,y,sin(a)*r,inner);
                point(cos(a)*outer,top,sin(a)*outer,edge);
                point(cos(b)*outer,top,sin(b)*outer,edge);
                point(cos(b)*r,y,sin(b)*r,inner);
            }
        }

        private void sphere(double x, double y, double z, double radius, int tint) {
            int rows = segments / 4;
            for (int i=0; i<rows; i++) {
                double a = PI*i/rows, b = PI*(i+1)/rows;
                for (int j=0; j<segments/2; j++) {
                    double u = 2*TAU*j/segments, v = 2*TAU*(j+1)/segments;
                    for (int k=0; k<4; k++) {
                        double lat = k<2 ? a:b, lon = k==0 || k==3 ? u:v;
                        point(x+radius*sin(lat)*cos(lon),y+radius*cos(lat),z+radius*sin(lat)*sin(lon),tint);
                    }
                }
            }
        }

        private void spiral(double phase, double turns, double radius, double height, double width, int color) {
            for (int i=0; i<segments; i++) {
                for (int k=0; k<4; k++) {
                    double t = (i + (k<2 ? 0:1)) / (double)segments;
                    double a = phase + TAU*turns*t;
                    double h = height*(.5-t);
                    double r = radius*(1+.09*sin(3*a));
                    double w = k==0 || k==3 ? 0 : width*sin(PI*t);
                    point(cos(a)*(r+w), h+w, sin(a)*(r+w), color);
                }
            }
        }

        void draw(DoomEffect f, double age) {
            double phase = age*.25 + (f.id().hashCode() & 255);
            double life = min(1, min(age+.25, f.ticks()-age)/4);
            switch (f.kind()) {
                case BOLT -> {
                    double r = .86+.04*sin(2*phase);
                    sphere(0,0,0,r,0xff02070a);
                    sphere(0,0,0,r*1.11,0x5720ff77);
                    for (int i=0; i<3; i++)
                        spiral(phase+i*TAU/3, .85, r*.99, 1.3, .105, 0xed75ffac);
                    Vec3 tail = f.velocity().normalize().scale(-1);
                    for (int i=1; i<=6; i++) {
                        double d = i*.48;
                        sphere(tail.x*d,tail.y*d,tail.z*d,.68-i*.09, ((104-i*15)<<24)|0x17ee75);
                    }
                }
                case PORTAL -> {
                    double r = sin(life*PI/2);
                    band(0,.016,0xff010209,r,.02,0xff031d15);
                    band(.82*r,.022,0x0018ff8a,r,.025,0xff95ffbf);
                    band(r,.025,0xff56ff90,1.24*r,.04,0x0000ef50);
                    for (int i=0; i<3; i++)
                        spiral(phase+i*TAU/3, .42, r*.96, .08, .09*r, 0xe5caffda);
                }
                case SOUL -> {
                    double a = phase*.65, r = .72*life;
                    double x = cos(a)*r, z = sin(a)*r, y = .48*sin(phase)+.24;
                    sphere(x,y,z,.18*life,0xf009251e);
                    sphere(x,y,z,.22*life,0x782bffa2);
                    for (int side : new int[]{-1,1})
                        sphere(x+.15*cos(a+side*.5),y+.02,z+.15*sin(a+side*.5),.038*life,0xffcaffdc);
                    spiral(a,1.5,r,1.8*life,.14*life,0xb72df08b);
                    spiral(a+PI,-1.3,r,.98*life,.11*life,0xe6061611);
                }
                case STOP -> {}
            }
        }
    }
}
