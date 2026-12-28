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
    static int activeCount() { return active.size(); }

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
                if (target == null || (camera.isFirstPerson && target == Minecraft.getInstance().player)) continue;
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
                    double r = radius*(1+.065*sin(3*a));
                    double w = k==0 || k==3 ? 0 : width*sin(PI*t);
                    point(cos(a)*(r+w), h+w, sin(a)*(r+w), color);
                }
            }
        }

        private void spark(double x, double y, double z, double radius, int tint) {
            for (int plane=0; plane<2; plane++) {
                double dx = plane == 0 ? radius : 0, dz = plane == 1 ? radius : 0;
                point(x-dx,y,z-dz,tint);
                point(x,y+2.3*radius,z,0xffe1ffed);
                point(x+dx,y,z+dz,tint);
                point(x,y-2.3*radius,z,tint);
            }
        }

        // A sweeping train of tapered cloth-like strands follows the spirit's face.
        private void spirit(double a, double r, double y, double life) {
            for (int strand=-2; strand<=2; strand++) {
                for (int i=0; i<segments; i++) {
                    for (int k=0; k<4; k++) {
                        double t = (i + (k<2 ? 0:1)) / (double)segments;
                        double angle = a - t*(2.45+.22*strand) + strand*.08;
                        double w = (k==0 || k==3 ? 1 : -1) * (.12-.025*abs(strand)) * (1-t);
                        double offset = .08*sin(t*10+a+strand) + w;
                        double height = y - t*(.94+.13*strand) + w + .065*strand;
                        point(cos(angle)*(r+offset), height, sin(angle)*(r+offset),
                            ((int)(215*(1-t))<<24) | (strand%2==0 ? 0x061815:0x4bffa4));
                    }
                }
            }
            double x = cos(a)*r, z = sin(a)*r;
            sphere(x,y,z,.195*life,0xff0a211e);
            sphere(x,y-.105*life,z,.135*life,0xff01100c);
            for (int side=-1; side<=1; side+=2) {
                double dx = cos(a)*(.177*life) - sin(a)*side*.076*life;
                double dz = sin(a)*(.177*life) + cos(a)*side*.076*life;
                sphere(x+dx,y+.018,z+dz,.046*life,0xff90ffab);
                spark(x+dx*1.17,y+.018,z+dz*1.17,.022*life,0xff80ffaa);
            }
            for (int i=0;i<segments;i++) {
                double t = (i*.61803399+a*.11)%1;
                double b = a-t*3.2;
                spark(cos(b)*(r+.16*sin(i)), y-.95*t+.19*cos(i*7), sin(b)*(r+.16*sin(i)),
                    .012*life*(1-t),0xff3cff91);
            }
        }

        void draw(DoomEffect f, double age) {
            double phase = age*.25 + (f.id().hashCode() & 255);
            double life = min(1, min(age+.25, f.ticks()-age)/4);
            switch (f.kind()) {
                case BOLT -> {
                    double r = .86+.04*sin(2*phase);
                    sphere(0,0,0,r,0xff02070a);
                    sphere(0,0,0,r*1.11,0x3020ff77);
                    for (int i=0;i<segments;i++) {
                        double b = phase+i*2.4;
                        double h = sin(phase*.75+i*4.73);
                        double radius = (1.08+.24*cos(i*4+phase))*sqrt(1-h*h);
                        spark(cos(b)*radius,h,sin(b)*radius,.035,0xff44ffa2);
                    }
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
                    band(.72*r,.022,0x0018ff8a,r,.025,0xff95ffbf);
                    band(.95*r,.028,0xff23ff7e,r,.031,0xfff1fff9);
                    for (int i=1; i<=5; i++) {
                        double orbit = .18+.13*i+.045*sin(phase+i);
                        band(orbit*r,.026,0x00000000,(orbit+.025)*r,.027,0xb115bb78);
                    }
                    for (int i=0;i<segments*2;i++) {
                        double b = TAU*i/(segments*2)+phase*.08;
                        double h = (age*.047+i*.618)%1;
                        double d = (1.03+.07*sin(5*b)) * r;
                        spark(cos(b)*d,.04+h*h*.52,sin(b)*d,.014*r*(1-h),0xff66ff93);
                    }
                    band(r,.025,0xff56ff90,1.24*r,.04,0x0000ef50);
                    for (int i=0; i<3; i++)
                        spiral(phase+i*TAU/3, .42, r*.96, .08, .032*r, 0xe5caffda);
                }
                case SOUL -> {
                    double a = phase*.65, r = .72*life;
                    spirit(a, r, .48*sin(phase)+.24, life);
                }
                case STOP -> {}
            }
        }
    }
}
