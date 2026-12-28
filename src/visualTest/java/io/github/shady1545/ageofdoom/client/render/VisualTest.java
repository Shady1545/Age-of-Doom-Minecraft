package io.github.shady1545.ageofdoom.client.render;

import io.github.shady1545.ageofdoom.visuals.DoomEffect;
import io.github.shady1545.ageofdoom.visuals.DoomVisuals;
import java.util.Arrays;
import mvhc.api.HeroApi;
import mvhc.item.PackItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class VisualTest implements FabricClientGameTest {
    private static void group(ServerPlayer owner, double shift) {
        var center = owner.position().add(shift, 0, 0);
        DoomVisuals.start(owner, DoomEffect.Kind.BOLT, center.add(1,1,0), new Vec3(.004,0,0), .24f, 320, -1);
        DoomVisuals.start(owner, DoomEffect.Kind.PORTAL, center, Vec3.ZERO, 1.4f, 320, -1);
        DoomVisuals.start(owner, DoomEffect.Kind.SOUL, center, Vec3.ZERO, 1, 320, owner.getId());
    }

    private static void measure(ClientGameTestContext c, int groups) {
        long[] times = new long[40];
        for (int i=0; i<times.length; i++) {
            c.waitTick();
            times[i] = c.computeOnClient(mc -> mc.getFrameTimeNs());
        }
        Arrays.sort(times);
        System.out.printf("AOD_FRAME groups=%d median=%.3fms p95=%.3fms%n",
                groups, times[20]/1e6, times[37]/1e6);
    }

    @Override public void runTest(ClientGameTestContext c) {
        try (var world = c.worldBuilder().create()) {
            world.getConnection().waitForChunksDownload();
            var server = world.getServer();
            var player = server.computeOnServer(s -> world.getConnection().getServerPlayer());
            server.runOnServer(s -> {
                for (var slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                        EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    player.setItemSlot(slot, PackItems.buildStack("ageofdoom:test_"+slot.getName(), 1));
                }
            });
            c.waitTicks(50);
            c.runOnClient(mc -> {
                if (!"ageofdoom:doom_v1".equals(HeroApi.heroOf(mc.player))) throw new AssertionError("Activation");
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
                mc.options.fov().set(56);
            });
            c.waitTicks(40);
            measure(c, 0);
            c.takeScreenshot("doom_front");
            server.runOnServer(s -> group(player, 0));
            c.waitTicks(16);
            c.runOnClient(mc -> {
                if (DoomRenderer.activeCount() != 3) throw new AssertionError("Delivery");
            });
            c.takeScreenshot("doom_magic");
            measure(c, 1);
            c.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            c.waitTicks(8);
            c.takeScreenshot("doom_arm");
            c.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            server.runOnServer(s -> {
                group(player, -.8);
                group(player, .8);
                group(player, -1.6);
            });
            c.waitTicks(12);
            measure(c, 4);
            c.runOnClient(mc -> {
                if (DoomRenderer.activeCount() != 12) throw new AssertionError("Concurrent effects");
            });
            server.runOnServer(s -> player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
            c.waitTicks(15);
            c.runOnClient(mc -> {
                if ("ageofdoom:doom_v1".equals(HeroApi.heroOf(mc.player)) || DoomRenderer.activeCount() != 0)
                    throw new AssertionError("Unequip did not cancel active effects");
            });
        }
    }
}
